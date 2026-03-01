/////////////////////////////////////////////////// META STATE /////////////////////////////////////////////////
let currentMetaTable = null;
let modalMode = null; 

/////////////////////////////////////////////////// LOAD LEFT-SIDE TABLE LIST /////////////////////////////////////////////////

function loadMetaPageTables() {
    fetch("/engine-1.0.0/tables")
        .then(res => res.json())
        .then(tables => {
            const list = document.getElementById("meta-page-tableList");
            list.innerHTML = "";

            if (!tables.length) return;

            tables.forEach((table, index) => {
                const btn = document.createElement("button");
                btn.textContent = table;
                btn.className = "meta-item";
                btn.onclick = () => selectTableMetaData(table, btn);
                list.appendChild(btn);

                if (index === 0) selectTableMetaData(table, btn);
            });
        });
}

/////////////////////////////////////////////////// LOAD METADATA /////////////////////////////////////////////////

function selectTableMetaData(tableName, btn) {
    currentMetaTable = tableName;
    document.querySelectorAll(".meta-item").forEach(b => b.classList.remove("active"));
    btn.classList.add("active");

    fetch(`/engine-1.0.0/metadata?table=${tableName}`)
        .then(res => res.json())
        .then(data => renderMetaTable(data, tableName));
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
        if (!newName || newName === tableName) {
            input.classList.add("hidden");
            titleText.classList.remove("hidden");
            return;
        }

        fetch("/engine-1.0.0/metadata/renameTable", {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ oldTable: tableName, newTable: newName })
        })
        .then(res => {
            if (!res.ok) throw new Error();
            loadMetaPageTables();
        })
        .catch(() => alert("Failed to rename table"));
    };

    titleText.onclick = () => {
        titleText.classList.add("hidden");
        input.classList.remove("hidden");
        input.focus();
    };

    input.onkeydown = (e) => { if (e.key === "Enter") input.blur(); };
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

    data.columns.forEach(col => {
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

            fetch("/engine-1.0.0/metadata/renameColumn", {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ 
                    table: tableName, 
                    oldColumn: col.name, 
                    newColumn: newName 
                })
            })
            .then(res => {
                if (!res.ok) throw new Error();
                // Refresh to update the internal state with the new name
                selectTableMetaData(tableName, document.querySelector(".meta-item.active"));
            })
            .catch(() => {
                alert("Rename failed");
                editInput.value = col.name; // Revert on error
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
            if (!confirm(`Remove column ${col.name}?`)) return;
            fetch(`/engine-1.0.0/metadata/removeColumn?table=${tableName}&column=${col.name}`, { method: "DELETE" })
                .then(res => { if (res.ok) selectTableMetaData(tableName, document.querySelector(".meta-item.active")); });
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
        if (confirm(`Delete table ${tableName}?`)) {
            fetch(`/engine-1.0.0/metadata/removeTable?table=${tableName}`, { method: "DELETE" })
                .then(res => { if (res.ok) loadMetaPageTables(); });
        }
    };

    addTd.append(addBtn, rmTableBtn);
    addRow.appendChild(addTd);
    tbody.appendChild(addRow);
    table.appendChild(tbody);
    container.appendChild(table);
}

/////////////////////////////////////////////////// MODALS /////////////////////////////////////////////////

document.getElementById("addTableBtn").addEventListener("click", () => {
    modalMode = "ADD_TABLE";
    const modal = document.getElementById("insertModal");
    const form = document.getElementById("insertForm");
    document.getElementById("insertSubmit").hidden = false;
    document.getElementById("insertRowSubmit").hidden = true;

    form.innerHTML = `
        <input id="newTableName" placeholder="Table name"><br>
        <input id="newTablePk" placeholder="Primary key"><br>
        <input id="newTablePkType" placeholder="Data Type">
    `;
    
    modal.classList.remove("hidden");

    document.getElementById("insertSubmit").onclick = () => {
        const table = document.getElementById("newTableName").value.trim();
        const primaryKey = document.getElementById("newTablePk").value.trim();
        const dataType = document.getElementById("newTablePkType").value.trim();

        if (!table || !primaryKey || !dataType) return alert("All fields required");

        fetch("/engine-1.0.0/metadata/newtable", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ table, primaryKey, dataType })
        }).then(res => {
            if (res.ok) {
                modal.classList.add("hidden");
                loadMetaPageTables();
            }
        });
    };
});

function openAddColumnModal(tableName) {
    modalMode = "ADD_COLUMN";
    const modal = document.getElementById("insertModal");
    const form = document.getElementById("insertForm");
    document.getElementById("insertSubmit").hidden = false;
    document.getElementById("insertRowSubmit").hidden = true;

    form.innerHTML = `
        <input id="newColName" placeholder="Column name"><br>
        <input id="newColType" placeholder="Data type"><br>
        <input id="newColRefT" placeholder="Reference table (optional)"><br>
        <input id="newColRefC" placeholder="Reference column (optional)">
    `;
    modal.classList.remove("hidden");

    document.getElementById("insertSubmit").onclick = () => {
        const payload = {
            table: tableName,
            column: document.getElementById("newColName").value.trim(),
            type: document.getElementById("newColType").value.trim(),
            refTable: document.getElementById("newColRefT").value.trim(),
            refColumn: document.getElementById("newColRefC").value.trim()
        };

        fetch("/engine-1.0.0/metadata/column", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        }).then(res => {
            if (res.ok) {
                modal.classList.add("hidden");
                selectTableMetaData(tableName, document.querySelector(".meta-item.active"));
            }
        });
    };
}

document.addEventListener("DOMContentLoaded", loadMetaPageTables);