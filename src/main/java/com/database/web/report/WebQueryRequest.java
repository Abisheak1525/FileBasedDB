package com.database.web.report;

import java.util.List;

import com.database.web.report.model.dto.DimensionDTO;
import com.database.web.report.model.dto.FilterDTO;
import com.database.web.report.model.dto.MeasureDTO;

public class WebQueryRequest {

    private String baseTable;
    private List<String> tables;
    private List<FilterDTO> filters;
    private List<DimensionDTO> dimensions;
    private List<MeasureDTO> measures;

    // private List<OrderByDTO> orderBy;
    // private List<String> projection;

    public List<String> getTables() {
        return tables;
    }

    public void setTables(List<String> tables) {
        this.tables = tables;
    }

    public WebQueryRequest() {}
    
    // getters & setters

    public void setBaseTable(String baseTable) {
        this.baseTable = baseTable;
    }
    
    public String getBaseTable() {
        return baseTable;
    }
    
    public void setFilters(List<FilterDTO> filters) {
        this.filters = filters;
    }

    public List<FilterDTO> getFilters() {
        return filters;
    }

    public List<DimensionDTO> getDimensions() {
        return dimensions;
    }

    public void setDimensions(List<DimensionDTO> dimensions) {
        this.dimensions = dimensions;
    }

    public List<MeasureDTO> getMeasures() {
        return measures;
    }

    public void setMeasures(List<MeasureDTO> measures) {
        this.measures = measures;
    }

}
