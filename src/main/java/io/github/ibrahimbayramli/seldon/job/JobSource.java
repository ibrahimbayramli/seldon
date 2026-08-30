package io.github.ibrahimbayramli.seldon.job;

import java.util.List;

/**
 * Discovers jobs from one scheduling mechanism.
 */
public interface JobSource {

	List<JobView> list();

}
