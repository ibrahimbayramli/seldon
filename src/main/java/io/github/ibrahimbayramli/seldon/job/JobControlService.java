package io.github.ibrahimbayramli.seldon.job;

import org.springframework.beans.factory.ObjectProvider;

/**
 * Dispatches pause and resume to the controller that owns the job.
 */
public class JobControlService {

	private final ObjectProvider<JobController> controllers;

	public JobControlService(ObjectProvider<JobController> controllers) {
		this.controllers = controllers;
	}

	public void pause(String jobId) throws Exception {
		controller(jobId).pause(jobId);
	}

	public void resume(String jobId) throws Exception {
		controller(jobId).resume(jobId);
	}

	public boolean paused(String jobId) {
		for (JobController controller : this.controllers) {
			if (controller.supports(jobId)) {
				return controller.paused(jobId);
			}
		}
		return false;
	}

	private JobController controller(String jobId) {
		for (JobController controller : this.controllers) {
			if (controller.supports(jobId)) {
				return controller;
			}
		}
		throw new NoSuchJobException(jobId);
	}

}
