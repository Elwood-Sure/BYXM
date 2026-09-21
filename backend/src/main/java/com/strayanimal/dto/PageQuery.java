package com.strayanimal.dto;

import lombok.Data;

@Data
public class PageQuery {

    private int page = 1;
    private int size = 10;
    private String sortField;
    private String sortOrder;
}
