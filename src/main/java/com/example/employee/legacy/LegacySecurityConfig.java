package com.example.employee.legacy;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LegacySecurityConfig {

	private static final Logger log = LoggerFactory.getLogger(LegacySecurityConfig.class);

	@PostConstruct
	public void installSecurityManager() {
		if (Boolean.getBoolean("legacy.security.manager.enabled")) {
			log.warn("legacy.security.manager.enabled is set but the Java SecurityManager "
				+ "was permanently disabled in JDK 24+ and is no longer available; ignoring.");
		}
	}
}
