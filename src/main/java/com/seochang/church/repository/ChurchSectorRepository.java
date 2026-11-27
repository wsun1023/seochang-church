package com.seochang.church.repository;

import com.seochang.church.entity.ChurchSector;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChurchSectorRepository extends JpaRepository<ChurchSector, Long> {
    List<ChurchSector> findAllByOrderBySortOrderAscIdAsc();
}
