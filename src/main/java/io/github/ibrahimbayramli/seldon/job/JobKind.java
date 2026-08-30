package io.github.ibrahimbayramli.seldon.job;

/**
 * How a job was registered in the host application.
 */
public enum JobKind {

	SCHEDULED,
	QUARTZ,
	BATCH

}
