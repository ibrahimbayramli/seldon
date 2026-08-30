package io.github.ibrahimbayramli.seldon;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SeldonPropertiesTests {

	@Test
	void addsLeadingSlash() {
		SeldonProperties properties = new SeldonProperties();
		properties.setPath("ops/jobs");
		assertThat(properties.getPath()).isEqualTo("/ops/jobs");
	}

	@Test
	void stripsTrailingSlash() {
		SeldonProperties properties = new SeldonProperties();
		properties.setPath("/seldon/");
		assertThat(properties.getPath()).isEqualTo("/seldon");
	}

	@Test
	void blankFallsBackToDefault() {
		SeldonProperties properties = new SeldonProperties();
		properties.setPath("  ");
		assertThat(properties.getPath()).isEqualTo("/seldon");
	}

	@Test
	void historySizeIsClamped() {
		SeldonProperties properties = new SeldonProperties();
		properties.setHistorySize(0);
		assertThat(properties.getHistorySize()).isEqualTo(1);
		properties.setHistorySize(9000);
		assertThat(properties.getHistorySize()).isEqualTo(500);
	}

	@Test
	void formatsApplicationLabel() {
		assertThat(SeldonProperties.formatLabel("demo")).isEqualTo("Demo");
		assertThat(SeldonProperties.formatLabel("demo-app")).isEqualTo("Demo App");
		assertThat(SeldonProperties.formatLabel("seldon_test")).isEqualTo("Seldon Test");
		assertThat(SeldonProperties.formatLabel("Demo uygulaması")).isEqualTo("Demo uygulaması");
	}

	@Test
	void applicationNameOverridesSpringName() {
		SeldonProperties properties = new SeldonProperties();
		properties.setApplicationName("Payments");
		assertThat(properties.applicationLabel("ignored")).isEqualTo("Payments");
	}

}
