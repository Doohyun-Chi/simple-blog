package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;

import com.simpleblog.entity.WorklogUsage;
import com.simpleblog.entity.WorklogUsageId;
import org.springframework.data.jpa.repository.JpaRepository;

/** The calls and tokens of the AGENT entries, by entry and model. */
public interface WorklogUsageRepository extends JpaRepository<WorklogUsage, WorklogUsageId> {

	List<WorklogUsage> findByIdEntryIdIn(Collection<Long> entryIds);

}
