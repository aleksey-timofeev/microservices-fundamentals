package com.alextim.storage.repository;

import com.alextim.storage.persistence.entity.Storage;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StorageRepository extends CrudRepository<Storage, Integer> {
    @Query("select s.id from Storage s where s.id in :ids")
    List<Integer> findExistingIds(@Param("ids") List<Integer> ids);
}
