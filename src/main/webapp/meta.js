/////////////////////////////////////////////////// META STATE /////////////////////////////////////////////////
let currentMetaTable = null;
let modalMode = null;

const COLUMN_TYPES = ["int", "string"];

/////////////////////////////////////////////////// LOAD LEFT-SIDE TABLE LIST /////////////////////////////////////////////////

// Rebuilds the table list and selects `selectName` (or the first table).
function loadMetaPageTables(selectName) {
    fetchJson("tables")
        .then(tables => {
            const list = document.getElementById("meta-page-tableList");
            list.innerHTML = "";

            if (!tables.length) {
                currentMetaTable = null;
                document.querySelector(".meta-page-table-metadata").innerHTML = "";
                return;
            }

            const wanted = tables.includes(selectName) ? selectName : tables[0];

            tables.forEach(table => {
                const btn = document.createElement("button");
                btn.textContent = table;
                btn.className = "meta-item";
                btn.onclick = () => selectTableMetaData(table, btn);
                list.appendChild(btn);

                if (table === wanted) selectTableMetaData(table, btn);
            });
        })
        .catch(err => alert("Could not load tables: " + err.message));
}

/////////////////////////////////////////////////// LOAD METADATA /////////////////////////////////////////////////

function selectTableMetaData(tableName, btn) {
    currentMetaTable = tableName;
    document.querySelectorAll(".meta-item").forEach(b => b.classList.remove("active"));
    if (btn) btn.classList.add("active");

    fetchJson(`metadata?table=${encodeURIComponent(tableName)}`)
        .then(data => renderMetaTable(data, tableName))
        .catch(err => alert("Could not load metadata: " + err.message));
}

function reloadCurrentMetaTable() {
    loadMetaPageTables(currentMetaTable);
}

/////////////////////////////////////////////////// RENDER META TABLE /////////////////////////////////////////////////

function renderMetaTable(data, tableName) {
    const container = document.querySelector(".meta-page-table-metadata");
    container.innerHTML = "";

    // --- TABLE TITLE SECTION ---
    const titleWrapper = document.createElement("div");
    titleWrapper.className = "meta-title-wrapper";

    const titleText = document.createElement("h3");
    titleText.textContent = tableName;
    titleText.className = "editable-text";

    const input = document.createElement("input");
    input.type = "text";
    input.value = tableName;
    input.className = "edit-input-title hidden";

    titleWrapper.append(titleText, input);
    container.appendChild(titleWrapper);

    const handleTableRename = () => {
        const newName = input.value.trim();
        input.classList.add("hidden");
        titleText.classList.remove("hidden");

        if (!newName || newName === tableName) {
            input.value = tableName;
            return;
        }

        fetchJson("metadata/renameTable", {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ oldTable: tableName, newTable: newName })
        })
        .then(() => refreshAllTableLists(newName))
        .catch(err => {
            input.value = tableName;
            alert("Rename failed: " + err.message);
        });
    };

    titleText.onclick = () => {
        titleText.classList.add("hidden");
        input.classList.remove("hidden");
        input.focus();
    };

    input.onkeydown = (e) => {
        if (e.key === "Enter") input.blur();
        if (e.key === "Escape") { input.value = tableName; input.blur(); }
    };
    input.onblur = handleTableRename;

    // --- COLUMNS TABLE SECTION ---
    const table = document.createElement("table");
    table.className = "meta-table";

    const thead = document.createElement("thead");
    const trh = document.createElement("tr");
    ["Column", "Type", "Reference Table", "Reference Column", "Remove"].forEach(t => {
        const th = document.createElement("th");
        th.textContent = t;
        trh.appendChild(th);
    });
    thead.appendChild(trh);
    table.appendChild(thead);

    const tbody = document.createElement("tbody");

    (data.columns || []).forEach(col => {
        const tr = document.createElement("tr");
        if (col.name === data.pk) tr.className = "pk-row";

        // --- COLUMN NAME CELL (DIRECT EDIT) ---
        const tdCol = document.createElement("td");

        const editInput = document.createElement("input");
        editInput.type = "text";
        editInput.value = col.name;
        editInput.className = "edit-input-in-meta-page";
        editInput.title = "Click to edit column name";

        tdCol.append(editInput);

        const handleColumnRename = () => {
            const newName = editInput.value.trim();

            // If empty or no change, revert to original
            if (!newName || newName === col.name) {
                editInput.value = col.name;
                return;
            }

            fetchJson("metadata/renameColumn", {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    table: tableName,
                    oldColumn: col.name,
                    newColumn: newName
                })
            })
            .then(() => {
                // Refresh to update the internal state with the new name
                reloadCurrentMetaTable();
                if (typeof loadAllColumns === "function") loadAllColumns();
            })
            .catch(err => {
                editInput.value = col.name; // Revert on error
                alert("Rename failed: " + err.message);
            });
        };

        // Save on Enter
        editInput.onkeydown = (e) => {
            if (e.key === "Enter") editInput.blur();
            if (e.key === "Escape") {
                editInput.value = col.name;
                editInput.blur();
            }
        };

        // Save on Blur (clicking away)
        editInput.onblur = handleColumnRename;

        // --- OTHER CELLS ---
        const tdType = document.createElement("td");
        tdType.textContent = col.type;

        const tdRefTable = document.createElement("td");
        const tdRefCol = document.createElement("td");
        tdRefTable.className = "readonly-cell";
        tdRefCol.className = "readonly-cell";

        let rt = "", rc = "";
        if (data.fk && data.fk[col.name]) {
            const fkVal = data.fk[col.name];
            if (typeof fkVal === "string") [rt, rc] = fkVal.split(".");
            else if (typeof fkVal === "object") { rt = fkVal.table; rc = fkVal.column; }
        }
        tdRefTable.textContent = rt;
        tdRefCol.textContent = rc;

        const tdRemove = document.createElement("td");
        const rmBtn = document.createElement("button");
        rmBtn.className = "meta-page-remove-col";
        rmBtn.textContent = "Remove";
        rmBtn.onclick = () => {
            if (col.name === data.pk) return alert("Cannot remove Primary Key");
            if (!confirm(`Remove column ${col.name}? Its values are deleted from every row.`)) return;
            const url = `metadata/removeColumn?table=${encodeURIComponent(tableName)}&column=${encodeURIComponent(col.name)}`;
            fetchJson(url, { method: "DELETE" })
                .then(() => {
                    reloadCurrentMetaTable();
                    if (typeof loadAllColumns === "function") loadAllColumns();
                })
                .catch(err => alert("Remove failed: " + err.message));
        };
        tdRemove.appendChild(rmBtn);

        tr.append(tdCol, tdType, tdRefTable, tdRefCol, tdRemove);
        tbody.appendChild(tr);
    });

    const addRow = document.createElement("tr");
    const addTd = document.createElement("td");
    addTd.colSpan = 5;

    const addBtn = document.createElement("button");
    addBtn.className = "add-column-metapage";
    addBtn.textContent = "Add Column";
    addBtn.onclick = () => openAddColumnModal(tableName);

    const rmTableBtn = document.createElement("button");
    rmTableBtn.className = "remove-table-metapage";
    rmTableBtn.textContent = "Remove Table";
    rmTableBtn.onclick = () => {
        if (!confirm(`Delete table ${tableName} and all of its data?`)) return;
        fetchJson(`metadata/removeTable?table=${encodeURIComponent(tableName)}`, { method: "DELETE" })
            .then(() => refreshAllTableLists())
            .catch(err => alert("Delete failed: " + err.message));
    };

    addTd.append(addBtn, rmTableBtn);
    addRow.appendChild(addTd);
    tbody.appendChild(addRow);
    table.appendChild(tbody);
    container.appendChild(table);
}

/////////////////////////////////////////////////// MODALS /////////////////////////////////////////////////

// A <select> with the supported column types.
function typeSelectHtml(id) {
    const options = COLUMN_TYPES.map(t => `<option value="${t}">${t}</option>`).join("");
    return `<select id="${id}">${options}</select>`;
}

function openMetaModal(title, formHtml) {
    document.getElementById("insertTitle").textContent = title;
    document.getElementById("insertForm").innerHTML = formHtml;
    document.getElementById("insertSubmit").hidden = false;
    document.getElementById("insertRowSubmit").hidden = true;
    document.getElementById("insertModal").classList.remove("hidden");
}

document.getElementById("addTableBtn").addEventListener("click", () => {
    modalMode = "ADD_TABLE";

    openMetaModal("Add Table", `
        <input id="newTableName" placeholder="Table name"><br>
        <input id="newTablePk" placeholder="Primary key column"><br>
        <label>Primary key type ${typeSelectHtml("newTablePkType")}</label>
    `);

    document.getElementById("insertSubmit").onclick = () => {
        const table = document.getElementById("newTableName").value.trim();
        const primaryKey = document.getElementById("newTablePk").value.trim();
        const dataType = document.getElementById("newTablePkType").value;

        if (!table || !primaryKey || !dataType) return alert("All fields required");

        fetchJson("metadata/newtable", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ table, primaryKey, dataType })
        })
        .then(() => {
            closeInsertModal();
            refreshAllTableLists(table);
        })
        .catch(err => alert("Create table failed: " + err.message));
    };
});

function openAddColumnModal(tableName) {
    modalMode = "ADD_COLUMN";

    openMetaModal(`Add Column to ${tableName}`, `
        <input id="newColName" placeholder="Column name"><br>
        <label>Type ${typeSelectHtml("newColType")}</label><br>
        <input id="newColRefT" placeholder="Reference table (optional)"><br>
        <input id="newColRefC" placeholder="Reference column (optional)">
    `);

    document.getElementById("insertSubmit").onclick = () => {
        const payload = {
            table: tableName,
            column: document.getElementById("newColName").value.trim(),
            type: document.getElementById("newColType").value,
            refTable: document.getElementById("newColRefT").value.trim(),
            refColumn: document.getElementById("newColRefC").value.trim()
        };

        if (!payload.column) return alert("Column name required");

        fetchJson("metadata/column", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        })
        .then(() => {
            closeInsertModal();
            reloadCurrentMetaTable();
            if (typeof loadAllColumns === "function") loadAllColumns();
        })
        .catch(err => alert("Add column failed: " + err.message));
    };
}

document.addEventListener("DOMContentLoaded", () => loadMetaPageTables());
