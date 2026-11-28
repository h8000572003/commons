package io.github.h800572003.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;

/**
 * LogbackConfig 執行期登錄／移除（外掛作業使用）
 */
@DisplayName("LogbackConfig 動態登錄")
class LogbackConfigDynamicTest {

	@TempDir
	Path logDir;

	final LogbackConfig config = new LogbackConfig();

	@BeforeEach
	void setUp() {
		LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
		context.putProperty("logPath", logDir.toString() + File.separator);
		context.putProperty("pattern", "%msg%n");
		context.putProperty("max.file.size", "10MB");
		context.putProperty("max.history", "1");
		context.putProperty("total.size.cap", "100MB");
	}

	@AfterEach
	void tearDown() {
		config.unregister("PLUGIN_TASK");
	}

	@Test
	@DisplayName("Given setup 之後 When registerAndSetup Then 立即掛上 appender、出現在類別清單並寫入檔案")
	void givenAfterSetup_whenRegisterAndSetup_thenAppenderAttached() throws Exception {
		config.setup();

		config.registerAndSetup("PLUGIN_TASK", "外掛作業", false, PluginTask.class);
		LoggerFactory.getLogger(PluginTask.class).info("hello");

		assertThat(appender()).isNotNull();
		assertThat(appender().isStarted()).isTrue();
		assertThat(config.getAllCategory()).extracting("key").containsExactly("PLUGIN_TASK");
		assertThat(config.getByLogType("PLUGIN_TASK")).exists();
	}

	@Test
	@DisplayName("Given 已登錄 When unregister Then appender 卸下並停止，類別清單移除")
	void givenRegistered_whenUnregister_thenAppenderStopped() {
		config.registerAndSetup("PLUGIN_TASK", "外掛作業", false, PluginTask.class);
		Appender<ILoggingEvent> attached = appender();

		assertThat(config.unregister("PLUGIN_TASK")).isTrue();

		assertThat(appender()).isNull();
		assertThat(attached.isStarted()).isFalse();
		assertThat(config.getAllCategory()).isEmpty();
	}

	@Test
	@DisplayName("Given 代碼已存在 When registerAndSetup Then 拒絕")
	void givenExists_whenRegisterAndSetup_thenRejected() {
		config.registerAndSetup("PLUGIN_TASK", "外掛作業", false, PluginTask.class);

		assertThatThrownBy(() -> config.registerAndSetup("PLUGIN_TASK", "外掛作業", false, PluginTask.class))
				.isInstanceOf(IllegalStateException.class).hasMessage("LOG 類別已存在:PLUGIN_TASK");
	}

	@Test
	@DisplayName("Given 代碼不存在 When unregister Then 回傳 false")
	void givenNotExists_whenUnregister_thenFalse() {
		assertThat(config.unregister("NONE")).isFalse();
	}

	private Appender<ILoggingEvent> appender() {
		return ((Logger) LoggerFactory.getLogger(PluginTask.class)).getAppender("PLUGIN_TASK");
	}

	static class PluginTask {
	}
}
