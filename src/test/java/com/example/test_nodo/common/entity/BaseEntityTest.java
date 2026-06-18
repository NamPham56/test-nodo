package com.example.test_nodo.common.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BaseEntityTest {

    @Test
    void prePersistSetsAdminAndDates() {
        TestEntity entity = new TestEntity();

        entity.prePersist();

        assertThat(entity.getCreatedDate()).isNotNull();
        assertThat(entity.getModifiedDate()).isNotNull();
        assertThat(entity.getCreatedBy()).isEqualTo("admin");
        assertThat(entity.getModifiedBy()).isEqualTo("admin");
    }

    @Test
    void preUpdateSetsModifiedByAdmin() {
        TestEntity entity = new TestEntity();

        entity.preUpdate();

        assertThat(entity.getModifiedDate()).isNotNull();
        assertThat(entity.getModifiedBy()).isEqualTo("admin");
    }

    private static class TestEntity extends BaseEntity {
    }
}
