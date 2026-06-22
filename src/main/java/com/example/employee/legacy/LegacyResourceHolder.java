package com.example.employee.legacy;

import org.springframework.stereotype.Component;

@Component
public class LegacyResourceHolder implements AutoCloseable {

	private volatile boolean cleaned;

	public boolean isCleaned() {
		return cleaned;
	}

	@Override
	public void close() {
		cleaned = true;
	}
}
