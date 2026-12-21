///////////////////////////////////////////////// SHARED ///////////////////////////////////////////////////////

// fetch() wrapper shared by report.js, data.js and meta.js: resolves with the
// parsed JSON body, rejects with an Error carrying the server's message.
function fetchJson(url, options) {
    return fetch(url, options).then(res =>
        res.text().then(text => {
            let body = null;
            try { body = text ? JSON.parse(text) : null; } catch (e) { body = null; }
            if (!res.ok || (body && body.error)) {
                const message = body && body.error ? body.error : `Request failed (HTTP ${res.status})`;
                throw new Error(message);
            }
            return body;
        })
    );
}

// Reloads every table list (Report selects, Data tab, Meta tab) after a schema change.
function refreshAllTableLists(selectMetaTable) {
    if (typeof loadTables === "function") loadTables();
    if (typeof loadDataPageTables === "function") loadDataPageTables();
    if (typeof loadMetaPageTables === "function") loadMetaPageTables(selectMetaTable);
}

///////////////////////////////////////////////// MAIN ///////////////////////////////////////////////////////
let reportPage = 1;
const reportRowsPerPage = 15;
let fullReportResult = null;

function showDiv(n) {
    const divs = document.querySelectorAll("#divs > div");
    const links = document.querySelectorAll("a");

    divs.forEach(d => d.classList.remove("visible"));
    links.forEach(l => l.classList.remove("active"));

    if (divs[n - 1]) divs[n - 1].classList.add("visible");
    if (links[n - 1]) links[n - 1].classList.add("active");
}

///////////////////////////////////////////////// CLONE ROW //////////////////////////////////////////////////

function cloneRow(containerId) {
    const container = document.getElementById(containerId);
    const template = container.querySelector(".table-row");
    const clone = template.cloneNode(true);

    clone.querySelectorAll("select, input").forEach(el => {
        el.value = "";
        el.disabled = false;
    });

    if (containerId === "measure-blocks") {
        const [agg, col] = clone.querySelectorAll("select");
        populateAggSelect(agg);
        col.innerHTML = "";
    }

    container.appendChild(clone);
}

function addTableRow() { cloneRow("table-blocks"); }
// function addMeasureRow() { cloneRow("measure-blocks"); }
function addMeasureRow() { cloneRow("measure-blocks"); populateFilterRows(); }
function addDimensionRow() { cloneRow("dimension-blocks"); }
// function addFilterRow() { cloneRow("filter-blocks");}
function addFilterRow() { cloneRow("filter-blocks"); populateFilterRows(); }

///////////////////////////////////////////////// APPLY QUERY /////////////////////////////////////////////////

function applyFilters() {
    const query = buildQueryFromUI();

    if (!query.baseTable) {
        alert("Please select a table");
        return;
    }

    fetchJson("query", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(query)
    })
    .then(data => {
        fullReportResult = data;
        reportPage = 1;
        renderReportPage();
    })
    .catch(err => alert("Query failed: " + err.message));
}

// function renderMeta(meta) {
//     document.querySelector(".data-page").innerHTML = `
//         <h3>Query Meta</h3>
//         <p><strong>Rows:</strong> ${meta.rowCount}</p>
//     `;
// }

///////////////////////////////////////////////// BUILD QUERY /////////////////////////////////////////////////

function buildQueryFromUI() {

    const tables = Array.from(document.querySelectorAll("#table-blocks select"))
        .map(s => s.value)
        .filter(v => v && v !== "Select table");

    const baseTable = tables[0];

    const query = {
        baseTable,
        tables,
        measures: [],
        dimensions: [],
        filters: []
    };

    const normalize = c => c.includes(".") ? c : `${baseTable}.${c}`;

    // ---------- MEASURES ----------
    document.querySelectorAll("#measure-blocks .table-row").forEach(row => {
        const [aggSel, colSel] = row.querySelectorAll("select");
        const type = aggSel?.value;
        const column = colSel?.value;

        if (!type || type === "Select aggregate") return;

        if (type === "COUNT") {
            query.measures.push({ type, column: null, alias: "count" });
            return;
        }

        if (!column || column === "Select column") return;

        query.measures.push({
            type,
            column: normalize(column),
            alias: `${type.toLowerCase()}_${column}`
        });
    });

    // ---------- DIMENSIONS ----------
    document.querySelectorAll("#dimension-blocks .table-row").forEach(row => {
        const col = row.querySelector(".dimension-column")?.value;
        if (!col || col === "Select dimension") return;
        query.dimensions.push({ column: normalize(col) });
    });

    // ---------- FILTERS ----------
    document.querySelectorAll("#filter-blocks .table-row").forEach(row => {
        const colSel = row.querySelector(".filter-column");
        const opSel  = row.querySelector(".filter-operator");
        const valInp = row.querySelector(".filter-value");

        if (!colSel || colSel.selectedIndex <= 0) return;
        if (!opSel || !opSel.value) return;
        if (!valInp || valInp.value.trim() === "") return;

        const opt = colSel.selectedOptions[0];

        query.filters.push({
            column: opt.value,
            operator: opSel.value,
            value: valInp.value.trim(),
            scope: opt.dataset.scope
        });
    });

    return query;
}

///////////////////////////////////////////////// RESULT TABLE ///////////////////////////////////////////////

function renderResultTable(result) {
    const table = document.getElementById("resultTable");
    table.innerHTML = "";
    table.style.display = "table";

    const thead = document.createElement("thead");
    const trh = document.createElement("tr");

    result.schema.forEach(col => {
        const th = document.createElement("th");
        th.textContent = col;
        trh.appendChild(th);
    });

    thead.appendChild(trh);
    table.appendChild(thead);

    const tbody = document.createElement("tbody");

    const totals = Array(result.schema.length).fill(0);
    const isNumericCol = Array(result.schema.length).fill(true);

    result.rows.forEach(r => {
        const tr = document.createElement("tr");

        r.forEach((c, i) => {
            const td = document.createElement("td");
            td.textContent = c;
            tr.appendChild(td);

            const num = Number(c);
            if (!isNaN(num)) {
                totals[i] += num;
            } else {
                isNumericCol[i] = false;
            }
        });

        tbody.appendChild(tr);
    });

    if (result.rows.length > 0) {
        const totalRow = document.createElement("tr");
        totalRow.style.fontWeight = "bold";
        totalRow.style.backgroundColor = "#eee";

        result.schema.forEach((_, i) => {
            const td = document.createElement("td");

            if (i === 0) {
                td.textContent = "Grand Total";
            } else if (isNumericCol[i]) {
                td.textContent = totals[i];
            } else {
                td.textContent = "";
            }

            totalRow.appendChild(td);
        });

        tbody.appendChild(totalRow);
    }

    table.appendChild(tbody);
}


///////////////////////////////////////////////// TABLES /////////////////////////////////////////////////////

let cachedTables = [];
let cachedColumns = [];

function getSelectedTables() {
    return Array.from(document.querySelectorAll("#table-blocks select"))
        .map(s => s.value)
        .filter(v => v && v !== "Select table");
}

document.addEventListener("change", e => {
    if (e.target.closest("#table-blocks select")) {
        loadAllColumns();
    }
});

function loadTables() {
    fetchJson("tables")
        .then(tables => {
            cachedTables = tables;
            document.querySelectorAll("#table-blocks select")
                .forEach(sel => {
                    const prev = sel.value;
                    populateTableSelect(sel, tables);
                    if (prev && tables.includes(prev)) sel.value = prev;
                });
            loadAllColumns();
        })
        .catch(err => alert("Could not load tables: " + err.message));
}

function populateTableSelect(select, tables) {
    select.innerHTML = "";

    const def = document.createElement("option");
    def.textContent = "Select table";
    def.value = "";
    def.selected = true;
    select.appendChild(def);

    tables.forEach(t => {
        const o = document.createElement("option");
        o.value = t;
        o.textContent = t;
        select.appendChild(o);
    });
}


///////////////////////////////////////////////// MEASURES ///////////////////////////////////////////////////

const AGG_FUNCTIONS = ["SUM", "AVG", "COUNT", "MIN", "MAX"];

document.addEventListener("change", e => {
    if (!e.target.closest("#measure-blocks")) return;

    const row = e.target.closest(".table-row");
    const [agg, col] = row.querySelectorAll("select");

    if (e.target === agg) {

        if (agg.value === "COUNT") {
            col.innerHTML = "";
            col.disabled = true;
        } else {
            col.disabled = false;
            populateMeasureColumnSelect(col, cachedColumns);
        }

        populateFilterRows();
        return;
    }
    
    if (e.target === col) {
        populateFilterRows();
    }
});

function loadAllColumns() {
    const tables = getSelectedTables();
    if (!tables.length) return;

    Promise.all(
        tables.map(t => fetchJson(`schema?table=${encodeURIComponent(t)}`))
    ).then(results => {
        cachedColumns = [];

        results.forEach((cols, i) => {
            cols.forEach(c => {
                cachedColumns.push({
                    name: `${tables[i]}.${c.name}`,
                    type: c.type
                });
            });
        });

        populateMeasureRows();
        populateDimensionRows(cachedColumns);
        populateFilterRows();
    })
    .catch(err => alert("Could not load columns: " + err.message));
}

function populateAggSelect(select) {
    select.innerHTML = "";
    const def = document.createElement("option");
    def.textContent = "Select aggregate";
    def.selected = true;
    select.appendChild(def);

    AGG_FUNCTIONS.forEach(fn => {
        const o = document.createElement("option");
        o.value = fn;
        o.textContent = fn;
        select.appendChild(o);
    });
}

function populateMeasureColumnSelect(select, columns) {
    select.innerHTML = "";
    const def = document.createElement("option");
    def.textContent = "Select column";
    def.value = "";
    def.selected = true;
    select.appendChild(def);

    columns.forEach(c => {
        const o = document.createElement("option");
        o.value = c.name;
        o.textContent = c.name;
        o.dataset.type = c.type;
        select.appendChild(o);
    });
}

// function populateMeasureRows() {
//     document.querySelectorAll("#measure-blocks .table-row")
//         .forEach(row => {
//             const [agg, col] = row.querySelectorAll("select");
//             populateAggSelect(agg);
//             col.innerHTML = "";
//         });
// }

function populateMeasureRows() {
    document.querySelectorAll("#measure-blocks .table-row")
        .forEach(row => {
            const [agg, col] = row.querySelectorAll("select");

            const prevAgg = agg.value;
            const prevCol = col.value;

            populateAggSelect(agg);
            if (prevAgg) agg.value = prevAgg;

            populateMeasureColumnSelect(col, cachedColumns);
            if (prevCol) col.value = prevCol;
        });
}


///////////////////////////////////////////////// DIMENSIONS /////////////////////////////////////////////////

// function populateDimensionRows(columns) {
//     document.querySelectorAll("#dimension-blocks .dimension-column")
//         .forEach(sel => {
//             sel.innerHTML = "Select dimension";
//             const def = document.createElement("option");
//             def.textContent = "Select dimension";
//             // def.disabled = true;
//             def.selected = true;
//             sel.appendChild(def);

//             columns.forEach(c => {
//                 const o = document.createElement("option");
//                 o.value = c.name;
//                 o.textContent = c.name;
//                 sel.appendChild(o);
//             });
//         });
// }

function populateDimensionRows(columns) {
    document.querySelectorAll("#dimension-blocks .dimension-column")
        .forEach(sel => {
            const prev = sel.value;
            sel.innerHTML = "";
            const def = document.createElement("option");
            def.textContent = "Select dimension";
            def.value = "";
            def.selected = true;
            sel.appendChild(def);

            columns.forEach(c => {
                const o = document.createElement("option");
                o.value = c.name;
                o.textContent = c.name;
                sel.appendChild(o);
            });

            if (prev) {
                const found = [...sel.options].find(o => o.value === prev);
                if (found) sel.value = prev;
            }
        });
}


///////////////////////////////////////////////// FILTERS ////////////////////////////////////////////////////

function getCurrentMeasuresFromUI() {
    const measures = [];

    document.querySelectorAll("#measure-blocks .table-row")
        .forEach(row => {
            const [agg, col] = row.querySelectorAll("select");
            if (!agg?.value) return;

            if (agg.value === "COUNT") {
                measures.push({ alias: "count" });
            } else if (col?.value && col.value !== "Select column") {
                measures.push({ alias: `${agg.value.toLowerCase()}_${col.value}` });
            }
        });

    return measures;
}

function getFilterableColumns(query) {
    const cols = [];

    cachedColumns.forEach(c =>
        cols.push({ name: c.name, type: c.type, scope: "WHERE" })
    );

    query.measures.forEach(m =>
        cols.push({ name: m.alias, type: "NUMBER", scope: "HAVING" })
    );

    return cols;
}

function populateFilterColumn(select, query) {
    select.innerHTML = "";
    const def = document.createElement("option");
    def.textContent = "Select column";
    def.value = "";
    def.selected = true;
    select.appendChild(def);

    getFilterableColumns(query).forEach(c => {
        const o = document.createElement("option");
        o.value = c.name;
        o.textContent = c.name;
        o.dataset.scope = c.scope;
        o.dataset.type = c.type;
        select.appendChild(o);
    });
}

function populateFilterOperator(select, type) {
    select.innerHTML = "";
    const ops = type === "STRING"
        ? ["EQ" ,"LIKE", "SW", "EW", "CN"]
        : ["EQ", "GT", "LT", "GTE", "LTE"];

    ops.forEach(op => {
        const o = document.createElement("option");
        o.value = op;
        o.textContent = op;
        select.appendChild(o);
    });
}

function setupFilterValueInput(input, type) {
    input.value = "";
    input.type = type === "STRING" ? "text" : "number";
}

document.addEventListener("change", e => {
    if (!e.target.classList.contains("filter-column")) return;

    const row = e.target.closest(".table-row");
    const opSel = row.querySelector(".filter-operator");
    const valInp = row.querySelector(".filter-value");
    const type = e.target.selectedOptions[0].dataset.type;

    populateFilterOperator(opSel, type);
    setupFilterValueInput(valInp, type);
});

// function populateFilterRows() {
//     const queryLike = { measures: getCurrentMeasuresFromUI() };

//     document.querySelectorAll("#filter-blocks .table-row")
//         .forEach(row => {
//             const colSel = row.querySelector(".filter-column");
//             if (colSel) populateFilterColumn(colSel, queryLike);
//         });
// }

function populateFilterRows() {

    const queryLike = { measures: getCurrentMeasuresFromUI() };

    document.querySelectorAll("#filter-blocks .table-row")
        .forEach(row => {

            const colSel = row.querySelector(".filter-column");
            const opSel  = row.querySelector(".filter-operator");
            const valInp = row.querySelector(".filter-value");

            if (!colSel) return;

            const prevCol = colSel.value;
            const prevOp  = opSel?.value;
            const prevVal = valInp?.value;

            populateFilterColumn(colSel, queryLike);

            if (prevCol) {
                const found = [...colSel.options].find(o => o.value === prevCol);
                if (found) colSel.value = prevCol;
            }

            if (prevOp) opSel.value = prevOp;
            if (prevVal) valInp.value = prevVal;
        });
}


//////////////////////////////////////////////////////Page Render////////////////////////////////////////////////////

function renderReportPage() {
    const start = (reportPage - 1) * reportRowsPerPage;
    const end   = start + reportRowsPerPage;

    const pageResult = {
        schema: fullReportResult.schema,
        rows: fullReportResult.rows.slice(start, end)
    };

    renderResultTable(pageResult);
    renderReportPagination();
}

function renderReportPagination() {
    const pagination = document.getElementById("reportPagination");
    if (!pagination) return;
    pagination.innerHTML = "";

    const totalRows = fullReportResult.rows.length;
    const totalPages = Math.max(1, Math.ceil(totalRows / reportRowsPerPage));

    const prev = document.createElement("button");
    prev.textContent = "Prev";
    prev.disabled = reportPage <= 1;
    prev.onclick = () => {
        reportPage--;
        renderReportPage();
    };

    const next = document.createElement("button");
    next.textContent = "Next";
    next.disabled = reportPage >= totalPages;
    next.onclick = () => {
        reportPage++;
        renderReportPage();
    };

    const info = document.createElement("span");
    info.textContent = `${reportPage} of ${totalPages}`;

    pagination.append(prev, info, next);
}

///////////////////////////////////////////////// INIT //////////////////////////////////////////////////////

document.addEventListener("DOMContentLoaded", () => {
    // all buttons are type="button"; never let Enter submit (and reload) the page
    document.getElementById("report-form").addEventListener("submit", e => e.preventDefault());
    loadTables();
    document.querySelectorAll("#measure-blocks .table-row")
        .forEach(row => populateAggSelect(row.querySelector("select")));
});
