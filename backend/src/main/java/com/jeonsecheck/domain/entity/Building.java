package com.jeonsecheck.domain.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "building",
    uniqueConstraints = @UniqueConstraint(name = "uk_building", columnNames = {"lawd_cd", "umd_name", "jibun"}),
    indexes = @Index(name = "idx_building_name", columnList = "name")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Building {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lawd_cd", length = 5, nullable = false)
    private String lawdCd;

    @Column(name = "umd_name", length = 20, nullable = false)
    private String umdName;

    @Column(name = "jibun", length = 20, nullable = false)
    private String jibun;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "build_year")
    private Integer buildYear;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static Building create(String lawdCd, String umdName, String jibun, String name, Integer buildYear) {
        Building b = new Building();
        b.lawdCd = lawdCd;
        b.umdName = umdName;
        b.jibun = jibun;
        b.name = name;
        b.buildYear = buildYear;
        b.createdAt = LocalDateTime.now();
        b.updatedAt = LocalDateTime.now();
        return b;
    }

    public void updateName(String name) {
        this.name = name;
        this.updatedAt = LocalDateTime.now();
    }
}
