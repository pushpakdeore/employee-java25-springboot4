package com.example.employee.legacy;

import org.springframework.stereotype.Component;

@Component
public class LegacyServiceFactory {

	public LegacyReportGenerator createReportGenerator() {
		try {
			return LegacyLeaveReportGenerator.class.getDeclaredConstructor().newInstance();
		} catch (ReflectiveOperationException ex) {
			throw new IllegalStateException("Unable to instantiate legacy report generator", ex);
		}
	}
}
