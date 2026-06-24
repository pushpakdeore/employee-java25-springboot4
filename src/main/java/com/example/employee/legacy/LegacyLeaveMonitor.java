package com.example.employee.legacy;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.stereotype.Component;

@Component
public class LegacyLeaveMonitor {

	private final Object pauseLock = new Object();
	private final AtomicBoolean running = new AtomicBoolean(false);
	private volatile boolean paused;
	private Thread monitorThread;

	@PostConstruct
	public void startMonitor() {
		running.set(true);
		monitorThread = new Thread(this::runLoop, "legacy-leave-monitor");
		monitorThread.setDaemon(true);
		monitorThread.start();
	}

	private void runLoop() {
		while (running.get()) {
			try {
				synchronized (pauseLock) {
					while (paused && running.get()) {
						pauseLock.wait();
					}
				}
				if (!running.get()) {
					break;
				}
				Thread.sleep(15000L);
			} catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				break;
			}
		}
	}

	public void pauseMonitor() {
		paused = true;
	}

	public void resumeMonitor() {
		synchronized (pauseLock) {
			paused = false;
			pauseLock.notifyAll();
		}
	}

	public void stopMonitor() {
		running.set(false);
		resumeMonitor();
		if (monitorThread != null) {
			monitorThread.interrupt();
		}
	}

	@PreDestroy
	public void shutdown() {
		if (monitorThread != null && monitorThread.isAlive()) {
			stopMonitor();
		}
	}
}
