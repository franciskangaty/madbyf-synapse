package com.madbyf.synapse.shared.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuditedEntityTest {

    private static final class TestView extends AuditedEntity {}

    @Test
    void generatedIdAndNewFlagAndSoftDeleteMarker() {
        TestView view = new TestView();
        assertThat(view.getId()).isNotNull();
        assertThat(view.isNew()).isTrue();
        assertThat(view.isMarkedDeleted()).isFalse();

        view.markDeleted();

        assertThat(view.isMarkedDeleted()).isTrue();
    }
}
