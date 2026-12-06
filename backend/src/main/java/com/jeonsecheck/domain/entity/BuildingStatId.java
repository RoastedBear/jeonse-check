package com.jeonsecheck.domain.entity;

import java.io.Serializable;
import java.util.Objects;

public class BuildingStatId implements Serializable {

    private Long buildingId;
    private int areaGroup;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuildingStatId that)) return false;
        return areaGroup == that.areaGroup && Objects.equals(buildingId, that.buildingId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(buildingId, areaGroup);
    }
}
