package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;

import com.simpleblog.entity.WorklogRef;
import org.springframework.data.jpa.repository.JpaRepository;

/** What the entries rest on. A row is never changed or removed. */
public interface WorklogRefRepository extends JpaRepository<WorklogRef, Long> {

	List<WorklogRef> findByEntryIdInOrderByIdAsc(Collection<Long> entryIds);

}
