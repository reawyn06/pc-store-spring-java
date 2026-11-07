package com.example.website_maytinh.dto;

import java.util.ArrayList;
import java.util.List;

/** Một nhóm bộ lọc trên sidebar, ví dụ: Socket -> [LGA1700 (5), AM4 (2)]. */
public class FacetGroup {

    public static class Value {
        private final String value;
        private final long count;
        public Value(String value, long count) { this.value = value; this.count = count; }
        public String getValue() { return value; }
        public long getCount() { return count; }
    }

    private final Integer attributeId;
    private final String name;
    private final List<Value> values = new ArrayList<>();

    public FacetGroup(Integer attributeId, String name) {
        this.attributeId = attributeId;
        this.name = name;
    }

    public Integer getAttributeId() { return attributeId; }
    public String getName() { return name; }
    public List<Value> getValues() { return values; }
}
