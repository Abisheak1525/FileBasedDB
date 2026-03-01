const editedRows = new Map();
let currentTable = null;
let maxId = 1;
let currentPage = 1;
let rowsPerPage = 20;
let fullTableData = null;
document.getElementById("addRowBtn").disabled = true;

function loadDataPageTables() {
    fetch("tables")
        .then(res => res.json())
        .then(tables => {
            const list = document.getElementById("tableList");
            list.innerHTML = "";

            tables.forEach(table => {
                const btn = document.createElement("button");
                btn.textContent = table;
                btn.className = "table-item";

                btn.addEventListener("click", () => {
                    selectTableForData(table, btn);
                });

                list.appendChild(btn);
            });
        });
}

function selectTableForData(tableName, button) {
    currentTable = tableName;

    document.querySelectorAll(".table-item")
        .forEach(b => b.classList.remove("active"));

    button.classList.add("active");

    document.getElementById("addRowBtn").disabled = false;

    const dataDiv = document.getElementById("tableData");

    fetch(`/engine-1.0.0/data?table=${tableName}`)
        .then(res => res.json())
        .then(data => {
            fullTableData = data;
            currentPage = 1;
            renderEditableTablePage();
        });
}


document.addEventListener("blur", e => {
    
    if (!(e.target instanceof Element)) return;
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

    fetch("/engine-1.0.0/update", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    })
    .then(res => {
        if (!res.ok) throw new Error("Update failed");
        return res.json();
    })
    .then(() => {
        cell.dataset.original = current;
        cell.classList.remove("edited");
    })
    .catch(() => {
        cell.textContent = original;
        alert("Update failed, reverted");
    });

}, true);

function renderEditableTable(data) {
    const container = document.getElementById("tableData");
    container.innerHTML = "";
    maxId = 0;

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

        if (!row || row.length === 0 || row[0] == null) return;

        const id = Number(row[0]);
        if (!isNaN(id) && id > maxId) {
            maxId = id;
        }

        const tr = document.createElement("tr");
        tr.dataset.rowId = row[0];

        data.schema.forEach((col, i) => {
            const td = document.createElement("td");
            td.textContent = row[i];
            td.dataset.column = col;
            td.dataset.original = row[i];

            if (col === "id") {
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
    console.log("deletd clicked!!!!!!")

    // const ok = confirm(`Delete row with id ${rowId}?`);
    // if (!ok) return;

    fetch("/engine-1.0.0/delete", {
        method: "POST", 
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            table: currentTable,
            id: rowId
        })
    })
    .then(res => {
        if (!res.ok) throw new Error("Delete failed");
        return res.json();
    })
    .then(() => {
        fullTableData.rows = fullTableData.rows.filter(
            r => String(r[0]) !== String(rowId)
        );
        renderEditableTablePage();
    })
    .catch(() => {
        alert("Delete failed");
    });
}

function buildInsertForm(schema) {
    const form = document.getElementById("insertForm");
    form.innerHTML = "";

    schema.forEach(col => {
        if (col.name === "id") return;

        const input = document.createElement("input");
        input.name = col.name;
        input.required = true;
        input.placeholder = col.name;

        input.type = col.type === "INT" ? "number" : "text";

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
    if (!currentTable) return;

    fetch(`/engine-1.0.0/schema?table=${currentTable}`)
        .then(res => res.json())
        .then(schema => {
            buildInsertForm(schema);

            document.getElementById("insertTitle").textContent =
                `Add Row to ${currentTable}`;

            document.getElementById("insertRowSubmit").hidden = false;
            document.getElementById("insertSubmit").hidden = true;

            document.getElementById("insertModal").classList.remove("hidden");
        });
}

document.getElementById("insertRowSubmit").onclick = e => {
    e.preventDefault();

    const form = document.getElementById("insertForm");
    const values = {};

    [...form.elements].forEach(el => {
        if (el.name) values[el.name] = el.value;
    });

    const newId = maxId + 1;

    fetch("/engine-1.0.0/insert", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            table: currentTable,
            values: {
                id: newId,
                ...values
            }
        })
    })
    .then(res => {
        if (!res.ok) throw new Error();
        closeInsertModal();
        reloadCurrentTable();
    })
    .catch(() => alert("Insert failed"));
};

function reloadCurrentTable() {
    if (!currentTable) return;

    fetch(`/engine-1.0.0/data?table=${currentTable}`)
        .then(res => res.json())
        .then(data =>{
            fullTableData = data;
            currentPage = 1;
            renderEditableTablePage();
        });
}

function renderEditableTablePage(){
    const start = (currentPage - 1) * rowsPerPage;
    const end = start + rowsPerPage;

    const pageData = {
        schema: fullTableData.schema,
        rows: fullTableData.rows.slice(start, end)
    }
    renderEditableTable(pageData);
    renderPaginagtionControls();
}

function renderPaginagtionControls() {
    const pagination = document.getElementById("pagination");
    pagination.innerHTML = "";

    const totalRows = fullTableData.rows.length;
    const totalPages = Math.ceil(totalRows / rowsPerPage);

    const prev = document.createElement("button");
    prev.textContent = "Prev";
    prev.disabled = currentPage === 1;
    prev.onclick = () => {
        currentPage--;
        renderEditableTablePage();
    };

    const next = document.createElement("button");
    next.textContent = "Next";
    next.disabled = currentPage === totalPages;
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

    if(e.key === "Escape"){
        e.preventDefault();
        e.target.textContent = e.target.dataset.original;
        e.target.blur();
    }

});

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("addRowBtn").disabled = true;
    loadDataPageTables();
});
