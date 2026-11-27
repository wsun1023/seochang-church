package com.seochang.church.repository;

import com.seochang.church.entity.ChurchHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChurchHistoryRepository extends JpaRepository<ChurchHistory, Long> {
    List<ChurchHistory> findAllByOrderBySortOrderAscIdAsc();
}
