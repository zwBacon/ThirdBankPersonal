package com.target.ufs.product.v2;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.entity.config.IdempotencyRecord;
import com.target.ufs.product.mapper.config.IdempotencyRecordMapper;
import com.target.ufs.product.service.v2.support.IdempotencyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * T01：幂等三态（占位 / 回放 / 冲突 / 在途）。
 */
@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    private static final String SCOPE = "PRD001:list:k1";

    @Mock
    private IdempotencyRecordMapper mapper;

    private IdempotencyService service;
    private final AtomicReference<IdempotencyRecord> saved = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        service = new IdempotencyService(mapper, new ObjectMapper());
        when(mapper.selectOne(any())).thenAnswer(inv -> saved.get());
        org.mockito.Mockito.lenient().doAnswer(inv -> {
            saved.set(inv.getArgument(0));
            return 1;
        }).when(mapper).insert(any(IdempotencyRecord.class));
    }

    @Test
    void firstCall_placesInProgressPlaceholder() {
        IdempotencyService.Check check = service.begin(SCOPE, "PRD001", "list", Map.of("v", 1));

        assertThat(check.replay()).isFalse();
        assertThat(saved.get().getStatus()).isEqualTo(IdempotencyService.IN_PROGRESS);
        assertThat(saved.get().getRequestHash()).hasSize(64);
        verify(mapper).insert(any(IdempotencyRecord.class));
    }

    @Test
    void successWithSameBody_replaysStoredResponse() {
        service.begin(SCOPE, "PRD001", "list", Map.of("v", 1));
        saved.get().setStatus(IdempotencyService.SUCCESS);
        saved.get().setResponseJson("{\"ok\":true}");

        IdempotencyService.Check check = service.begin(SCOPE, "PRD001", "list", Map.of("v", 1));

        assertThat(check.replay()).isTrue();
        assertThat(check.responseJson()).isEqualTo("{\"ok\":true}");
    }

    @Test
    void successWithDifferentBody_conflicts() {
        service.begin(SCOPE, "PRD001", "list", Map.of("v", 1));
        saved.get().setStatus(IdempotencyService.SUCCESS);

        assertThatThrownBy(() -> service.begin(SCOPE, "PRD001", "list", Map.of("v", 2)))
                .isInstanceOf(com.target.ufs.product.common.exception.V2BizException.class)
                .extracting(e -> ((com.target.ufs.product.common.exception.V2BizException) e)
                        .getErrorCode().getCode())
                .isEqualTo("P01103");
    }

    @Test
    void inProgress_blocksDuplicateSubmit() {
        IdempotencyRecord r = new IdempotencyRecord();
        r.setId(1L);
        r.setStatus(IdempotencyService.IN_PROGRESS);
        r.setRequestHash("x");
        saved.set(r);

        assertThatThrownBy(() -> service.begin(SCOPE, "PRD001", "list", Map.of("v", 1)))
                .isInstanceOf(com.target.ufs.product.common.exception.V2BizException.class)
                .extracting(e -> ((com.target.ufs.product.common.exception.V2BizException) e)
                        .getErrorCode().getCode())
                .isEqualTo("P01104");
    }

    @Test
    void failed_allowsRetry() {
        service.begin(SCOPE, "PRD001", "list", Map.of("v", 1));
        saved.get().setStatus(IdempotencyService.FAILED);
        saved.get().setVersion(1);

        IdempotencyService.Check check = service.begin(SCOPE, "PRD001", "list", Map.of("v", 1));

        assertThat(check.replay()).isFalse();
        verify(mapper).updateById(any(IdempotencyRecord.class));
    }

    @Test
    void markSuccess_writesResponseJson() {
        service.begin(SCOPE, "PRD001", "list", Map.of("v", 1));
        saved.get().setVersion(1);

        service.markSuccess(SCOPE, Map.of("ok", true));

        verify(mapper, org.mockito.Mockito.atLeastOnce()).updateById(any(IdempotencyRecord.class));
    }
}
