const editedRows = new Map();
let currentTable = null;
let maxId = 1;
let currentPage = 1;
let rowsPerPage = 20;
let fullTableData = null;
document.getElementById("addRowBtn").disabled = true;

// Pressing Enter in a single-field modal form would otherwise submit the
// form and reload the page.
document.getElementById("insertForm").addEventListener("submit", e => e.preventDefault());

function loadDataPageTables() {
    fetchJson("tables")
        .then(tables => {
            const list = document.getElementById("tableList");
            list.innerHTML = "";

            if (currentTable && !tables.includes(currentTable)) {
                // The table was deleted or renamed on the Meta tab.
                currentTable = null;
                fullTableData = null;
                document.getElementById("tableData").innerHTML = "";
                document.getElementById("pagination").innerHTML = "";
                document.getElementById("addRowBtn").disabled = true;
            }

            tables.forEach(table => {
                const btn = document.createElement("button");
                btn.textContent = table;
                btn.className = "table-item";
                if (table === currentTable) btn.classList.add("active");

                btn.addEventListener("click", () => {
                    selectTableForData(table, btn);
                });

                list.appendChild(btn);
            });
        })
        .catch(err => alert("Could not load tables: " + err.message));
}

function selectTableForData(tableName, button) {
    currentTable = tableName;

    document.querySelectorAll(".table-item")
        .forEach(b => b.classList.remove("active"));

    button.classList.add("active");

    document.getElementById("addRowBtn").disabled = false;

    loadTableData(1);
}

// Fetches the current table and shows `page` (clamped to the last page).
function loadTableData(page) {
    if (!currentTable) return;

    fetchJson(`data?table=${encodeURIComponent(currentTable)}`)
        .then(data => {
            fullTableData = data;
            currentPage = page;
            renderEditableTablePage();
        })
        .catch(err => alert("Could not load data: " + err.message));
}

function primaryKeyOf(data) {
    return data && data.pk ? data.pk : (data && data.schema ? data.schema[0] : null);
}

// The primary key is generated (max + 1) only when it is an int column.
function isAutoIdTable(data) {
    const pk = primaryKeyOf(data);
    const idx = data.schema.indexOf(pk);
    return idx >= 0 && data.types && data.types[idx] === "int";
}

// Highest numeric id over ALL rows, not just the visible page.
function computeMaxId(data) {
    const pkIdx = Math.max(0, data.schema.indexOf(primaryKeyOf(data)));
    let max = 0;
    data.rows.forEach(r => {
        const id = Number(r[pkIdx]);
        if (!isNaN(id) && id > max) max = id;
    });
    return max;
}


document.addEventListener("blur", e => {

    if (!e.target.matches("[contenteditable]")) return;

    const cell = e.target;
    const row = cell.closest("tr");

    const rowId   = row.dataset.rowId;
    const column  = cell.dataset.column;
    const original = cell.dataset.original;
    const current  = cell.textContent.trim();

    if (current === original) return;
    if(!currentTable){
        cell.textContent = original;
        return;
    }

    const payload = {
        table: currentTable,
        where: { id: rowId },
        set: { [column]: current }
    };

    fetchJson("update", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    })
    .then(() => {
        cell.dataset.original = current;
        cell.classList.remove("edited");
        // keep the cached copy in sync so paging does not show the old value
        const colIdx = fullTableData.schema.indexOf(column);
        const pkIdx = Math.max(0, fullTableData.schema.indexOf(primaryKeyOf(fullTableData)));
        const cached = fullTableData.rows.find(r => String(r[pkIdx]) === String(rowId));
        if (cached && colIdx >= 0) cached[colIdx] = current;
    })
    .catch(err => {
        cell.textContent = original;
        cell.classList.remove("edited");
        alert("Update failed, reverted: " + err.message);
    });

}, true);

function renderEditableTable(data) {
    const container = document.getElementById("tableData");
    container.innerHTML = "";

    const pk = primaryKeyOf(data);
    const pkIdx = Math.max(0, data.schema.indexOf(pk));

    const table = document.createElement("table");
    table.className = "editable-table";

    const thead = document.createElement("thead");
    const trh = document.createElement("tr");

    data.schema.forEach(col => {
        const th = document.createElement("th");
        th.textContent = col;
        trh.appendChild(th);
    });

    const actionTh = document.createElement("th");
    actionTh.textContent = "Actions";
    trh.appendChild(actionTh);

    thead.appendChild(trh);
    table.appendChild(thead);

    const tbody = document.createElement("tbody");

    data.rows.forEach(row => {

        if (!row || row.length === 0 || row[pkIdx] == null) return;

        const tr = document.createElement("tr");
        tr.dataset.rowId = row[pkIdx];

        data.schema.forEach((col, i) => {
            const td = document.createElement("td");
            const value = row[i] == null ? "" : row[i];
            td.textContent = value;
            td.dataset.column = col;
            td.dataset.original = value;

            if (col === pk) {
                // the primary key identifies the row; it is not edited inline
                td.contentEditable = "false";
                td.classList.add("readonly");
            } else {
                td.contentEditable = "true";
            }

            tr.appendChild(td);
        });

        const actionTd = document.createElement("td");
        const delBtn = document.createElement("button");

        delBtn.textContent = "Delete";
        delBtn.className = "delete-btn";

        delBtn.addEventListener("click", () => {
            deleteRow(tr.dataset.rowId);
        });

        actionTd.appendChild(delBtn);
        tr.appendChild(actionTd);

        tbody.appendChild(tr);
    });

    table.appendChild(tbody);
    container.appendChild(table);
}

function deleteRow(rowId) {

    if (!currentTable) return;
    console.log("delete clicked!!!!!!")

    fetchJson("delete", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            table: currentTable,
            id: rowId
        })
    })
    .then(() => {
        const pkIdx = Math.max(0, fullTableData.schema.indexOf(primaryKeyOf(fullTableData)));
        fullTableData.rows = fullTableData.rows.filter(
            r => String(r[pkIdx]) !== String(rowId)
        );
        renderEditableTablePage();
    })
    .catch(err => {
        alert("Delete failed: " + err.message);
    });
}

// `schema` is the /schema response: [{ name, type: "INTEGER" | "STRING" }]
function buildInsertForm(schema, skipColumn) {
    const form = document.getElementById("insertForm");
    form.innerHTML = "";

    schema.forEach(col => {
        if (col.name === skipColumn) return;

        const input = document.createElement("input");
        input.name = col.name;
        input.placeholder = col.name;

        input.type = col.type === "INTEGER" ? "number" : "text";
        if (input.type === "number") input.step = "1";

        const br = document.createElement("br");
        form.appendChild(input);
        form.appendChild(br);

    });
}

function closeInsertModal() {
    document.getElementById("insertModal").classList.add("hidden");
    document.getElementById("insertForm").innerHTML = "";
    document.getElementById("insertRowSubmit").hidden = true;
    document.getElementById("insertSubmit").hidden = true;
}


document.getElementById("addRowBtn").addEventListener("click", () => {
    openInsertModal();
});

function openInsertModal() {
    if (!currentTable || !fullTableData) return;

    fetchJson(`schema?table=${encodeURIComponent(currentTable)}`)
        .then(schema => {
            const autoId = isAutoIdTable(fullTableData);
            buildInsertForm(schema, autoId ? primaryKeyOf(fullTableData) : null);

            document.getElementById("insertTitle").textContent =
                `Add Row to ${currentTable}`;

            document.getElementById("insertRowSubmit").hidden = false;
            document.getElementById("insertSubmit").hidden = true;

            document.getElementById("insertModal").classList.remove("hidden");
        })
        .catch(err => alert("Could not load schema: " + err.message));
}

document.getElementById("insertRowSubmit").onclick = e => {
    e.preventDefault();

    const form = document.getElementById("insertForm");
    const values = {};

    [...form.elements].forEach(el => {
        if (el.name) values[el.name] = el.value;
    });

    if (isAutoIdTable(fullTableData)) {
        values[primaryKeyOf(fullTableData)] = computeMaxId(fullTableData) + 1;
    }

    fetchJson("insert", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            table: currentTable,
            values
        })
    })
    .then(() => {
        closeInsertModal();
        reloadCurrentTable();
    })
    .catch(err => alert("Insert failed: " + err.message));
};

function reloadCurrentTable() {
    // show the last page, where the new row was appended
    loadTableData(Number.MAX_SAFE_INTEGER);
}

function totalPagesOf(data) {
    return Math.max(1, Math.ceil(data.rows.length / rowsPerPage));
}

function renderEditableTablePage(){
    currentPage = Math.min(Math.max(1, currentPage), totalPagesOf(fullTableData));
    maxId = computeMaxId(fullTableData);

    const start = (currentPage - 1) * rowsPerPage;
    const end = start + rowsPerPage;

    const pageData = {
        schema: fullTableData.schema,
        types: fullTableData.types,
        pk: fullTableData.pk,
        rows: fullTableData.rows.slice(start, end)
    }
    renderEditableTable(pageData);
    renderPaginationControls();
}

function renderPaginationControls() {
    const pagination = document.getElementById("pagination");
    pagination.innerHTML = "";

    const totalPages = totalPagesOf(fullTableData);

    const prev = document.createElement("button");
    prev.textContent = "Prev";
    prev.disabled = currentPage <= 1;
    prev.onclick = () => {
        currentPage--;
        renderEditableTablePage();
    };

    const next = document.createElement("button");
    next.textContent = "Next";
    next.disabled = currentPage >= totalPages;
    next.onclick = () => {
        currentPage++;
        renderEditableTablePage();
    };

    const info = document.createElement("span");
    info.textContent = `${currentPage} of ${totalPages}`;

    pagination.append(prev, info, next);
}


document.addEventListener("input", e => {
    if (e.target.matches("[contenteditable]")) {
        e.target.classList.add("edited");
    }
});

document.addEventListener("keydown", e => {
    if (!e.target.matches("[contenteditable]")) return;

    if (e.key === "Enter") {
        e.preventDefault();
        e.target.blur();
    }

    if (e.key === "Escape") {
        e.preventDefault();
        e.target.textContent = e.target.dataset.original;
        e.target.classList.remove("edited");
        e.target.blur();
    }

});

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("addRowBtn").disabled = true;
    loadDataPageTables();
});
