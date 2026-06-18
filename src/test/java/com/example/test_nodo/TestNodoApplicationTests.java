package com.example.test_nodo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TestNodoApplicationTests {

	@Test
	void applicationClassCanBeCreated() {
		assertThat(new TestNodoApplication()).isNotNull();
	}

}
