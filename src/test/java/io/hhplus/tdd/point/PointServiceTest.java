package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


class PointServiceTest {

    private PointService pointService;
    private UserPointTable userPointTable;
    private PointHistoryTable pointHistoryTable;

    @BeforeEach
    void setUp() {
        // 'database' 패키지의 실제 구현체를 직접 생성
        // 매 테스트마다 깨끗한 상태로 시작
        userPointTable = new UserPointTable();
        pointHistoryTable = new PointHistoryTable();
        pointService = new PointService(userPointTable, pointHistoryTable);
    }

    /**
     * 테스트 케이스 1:
     * 신규 유저(0P)가 1000 포인트를 충전합니다.
     * 의미:
     * 기능의 가장 기본 단위인 '신규 사용자에게 포인트를 충전'하는 로직이 올바르게 동작하는 지 확인
     * 검증:
     * 1. 반환된 UserPoint의 포인트가 1000인가?
     * 2. 실제 DB(UserPointTable)에 1000이 저장되었는가? (상태 기반 검증)
      */
    @Test
    @DisplayName("1. 유저(0 P)가 1000 포인트를 충전한다 (상태 기반 검증)")
    void charge_newUser_shouldSave1000P() {
        // given - 준비
        long userId = 1L;
        long amountToCharge = 1000L;
        
        // when - 실행
        UserPoint resultPoint = pointService.charge(userId, amountToCharge);

        // then - 검증
        // 1. 반환값 검증
        assertThat(resultPoint.point()).isEqualTo(1000L);
        
        // 2. DB 상태 검증 (상태 기반 검증)
        UserPoint pointInDb = userPointTable.selectById(userId);
        assertThat(pointInDb.point()).isEqualTo(1000L);
    }

    /**
     * 테스트 케이스 2:
     * 기존 유저(500P)가 1000 포인트를 추가 충전합니다.
     * 의미:
     * 기능의 가장 기본 단위인 '기존 사용자에게 포인트를 충전'하는 로직이 올바르게 동작하는 지 확인
     * 검증:
     * 1. 최종 포인트가 500 + 1000 = 1500 인가?
     */
    @Test
    @DisplayName("2. 이미 500 포인트를 가진 유저가 추가로 1000 포인트를 충전한다")
    void charge_existingUser_shouldHaveCombinedAmount() {
        // given - 준비
        long userId = 1L;
        long initialPoint = 500L;
        long amountToCharge = 1000L;
        // 미리 500 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialPoint);

        // when - 실행
        UserPoint resultPoint = pointService.charge(userId, amountToCharge);

        // then - 검증 (상태 기반)
        // 1. 최종 포인트가 500 + 1000 = 1500 인지 확인
        assertThat(resultPoint.point()).isEqualTo(1500L);
        
        // 2. DB의 실제 상태가 1500 인지 확인
        UserPoint pointInDb = userPointTable.selectById(userId);
        assertThat(pointInDb.point()).isEqualTo(1500L);
    }

    /**
     * 테스트 케이스 3 (0원):
     * 충전 금액이 0원일 경우 예외가 발생해야 함
     * 의미:
     * 예외 시나리오의 방어 
     */
    @Test
    @DisplayName("3. 0 포인트를 충전하면 예외가 발생한다")
    void charge_zeroAmount_shouldThrowError() {
        // given - 준비
        long userId = 1L;
        long amountToCharge = 0L;

        // when & then - 실행 및 예외 검증
        // pointService.charge()를 실행했을 때,
        // IllegalArgumentException이 발생하는지 검증합니다.
        assertThatThrownBy(() -> {
            pointService.charge(userId, amountToCharge);
        })
        .isInstanceOf(IllegalArgumentException.class)
        // (선택) 예외 메시지도 검증할 수 있습니다.
        .hasMessageContaining("충전 금액은 0보다 커야 합니다");
    }

    /**
     * 테스트 케이스 3 (음수):
     * 충전 금액이 음수일 경우 예외가 발생해야 합니다.
     * 의미:
     * 예외 시나리오의 방어 
     */
    @Test
    @DisplayName("3. 음수 포인트를 충전하면 예외가 발생한다")
    void charge_negativeAmount_shouldThrowError() {
        // given - 준비
        long userId = 1L;
        long amountToCharge = -100L;

        // when & then - 실행 및 예외 검증
        assertThatThrownBy(() -> {
            pointService.charge(userId, amountToCharge);
        })
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("충전 금액은 0보다 커야 합니다");
    }

    /**
     * 테스트 케이스 4:
     * 충전 금액이 최대 충전 금액(1,000,000원)을 초과할 경우 예외가 발생해야 합니다.
     * 의미:
     * 예외 시나리오의 방어 및 비즈니스 규칙 검증
     */
    @Test
    @DisplayName("4. 최대 충전 금액을 초과하면 예외가 발생한다")
    void charge_exceedMaxAmount_shouldThrowError() {
        // given - 준비
        long userId = 1L;
        long maxChargeAmount = 1_000_000L;
        long amountToCharge = maxChargeAmount + 1L; // 최대 금액 초과

        // when & then - 실행 및 예외 검증
        // pointService.charge()를 실행했을 때,
        // IllegalArgumentException이 발생하는지 검증합니다.
        assertThatThrownBy(() -> {
            pointService.charge(userId, amountToCharge);
        })
        .isInstanceOf(IllegalArgumentException.class)
        // (선택) 예외 메시지도 검증할 수 있습니다.
        .hasMessageContaining("충전 금액은 최대");
    }

    /**
     * 테스트 케이스 5:
     * 충전 성공 시 PointHistoryTable에 이력이 올바르게 저장되는지 확인합니다.
     * 의미:
     * 충전 성공 시 이력 생성 여부 및 데이터 정확성 검증
     * 검증:
     * 1. 저장된 이력의 userId가 충전 요청한 유저와 일치하는가?
     * 2. 저장된 amount가 충전 요청 금액과 동일한가?
     * 3. TransactionType이 정확히 CHARGE로 기록되었는가?
     * 4. 저장 시점의 타임스탬프(updateMillis)가 유효한가?
     */
    @Test
    @DisplayName("5. 충전 성공 시 포인트 이력이 올바르게 저장된다")
    void charge_success_shouldCreateHistory() {
        // given - 준비
        long userId = 1L;
        long amountToCharge = 1000L;
        long beforeChargeTime = System.currentTimeMillis();

        // when - 실행
        pointService.charge(userId, amountToCharge);

        // then - 검증
        // 1. 이력이 생성되었는지 확인
        List<PointHistory> histories = pointHistoryTable.selectAllByUserId(userId);
        assertThat(histories).hasSize(1);

        // 2. 저장된 이력의 데이터 정확성 검증
        PointHistory history = histories.get(0);
        assertThat(history.userId()).isEqualTo(userId);
        assertThat(history.amount()).isEqualTo(amountToCharge);
        assertThat(history.type()).isEqualTo(TransactionType.CHARGE);
        
        // 3. 타임스탬프가 유효한지 확인 (충전 전 시간 이후여야 함)
        long afterChargeTime = System.currentTimeMillis();
        assertThat(history.updateMillis()).isGreaterThanOrEqualTo(beforeChargeTime);
        assertThat(history.updateMillis()).isLessThanOrEqualTo(afterChargeTime);
    }

    /**
     * 테스트 케이스 6:
     * 충전 실패 시(유효하지 않은 금액) PointHistoryTable에 이력이 생성되지 않는지 확인합니다.
     * 의미:
     * 충전 실패 시 이력 미생성 검증
     * 검증:
     * 1. 예외 발생 전 이력 개수와 예외 발생 후 이력 개수가 동일한가?
     */
    @Test
    @DisplayName("6. 충전 실패 시 포인트 이력이 생성되지 않는다")
    void charge_failure_shouldNotCreateHistory() {
        // given - 준비
        long userId = 1L;
        long invalidAmount = 0L; // 유효하지 않은 금액

        // 예외 발생 전 이력 개수 확인
        List<PointHistory> historiesBefore = pointHistoryTable.selectAllByUserId(userId);
        int historyCountBefore = historiesBefore.size();

        // when & then - 실행 및 예외 검증
        assertThatThrownBy(() -> {
            pointService.charge(userId, invalidAmount);
        })
        .isInstanceOf(IllegalArgumentException.class);

        // 예외 발생 후 이력 개수 확인 (변화가 없어야 함)
        List<PointHistory> historiesAfter = pointHistoryTable.selectAllByUserId(userId);
        assertThat(historiesAfter).hasSize(historyCountBefore);
    }

    /**
     * 테스트 케이스 7:
     * 한 유저가 여러 번 충전했을 때, 각 충전 내역이 개별적으로 모두 저장되는지 확인합니다.
     * 의미:
     * 다건 충전 시 이력 누적 검증
     * 검증:
     * 1. selectAllByUserId 조회 시 저장한 횟수만큼의 리스트가 반환되는가?
     * 2. 각 이력의 데이터가 올바르게 저장되었는가?
     */
    @Test
    @DisplayName("7. 다건 충전 시 포인트 이력이 누적되어 저장된다")
    void charge_multipleTimes_shouldAccumulateHistory() {
        // given - 준비
        long userId = 1L;
        long firstChargeAmount = 1000L;
        long secondChargeAmount = 2000L;
        long thirdChargeAmount = 500L;

        // when - 실행
        pointService.charge(userId, firstChargeAmount);
        pointService.charge(userId, secondChargeAmount);
        pointService.charge(userId, thirdChargeAmount);

        // then - 검증
        // 1. 저장한 횟수만큼 이력이 생성되었는지 확인
        List<PointHistory> histories = pointHistoryTable.selectAllByUserId(userId);
        assertThat(histories).hasSize(3);

        // 2. 각 이력의 데이터 정확성 검증
        assertThat(histories.get(0).amount()).isEqualTo(firstChargeAmount);
        assertThat(histories.get(0).type()).isEqualTo(TransactionType.CHARGE);
        assertThat(histories.get(0).userId()).isEqualTo(userId);

        assertThat(histories.get(1).amount()).isEqualTo(secondChargeAmount);
        assertThat(histories.get(1).type()).isEqualTo(TransactionType.CHARGE);
        assertThat(histories.get(1).userId()).isEqualTo(userId);

        assertThat(histories.get(2).amount()).isEqualTo(thirdChargeAmount);
        assertThat(histories.get(2).type()).isEqualTo(TransactionType.CHARGE);
        assertThat(histories.get(2).userId()).isEqualTo(userId);
    }

    /**
     * 테스트 케이스 8:
     * 기존 잔액과 충전 금액의 합이 최대 보유 한도(1,000,000원)를 초과할 경우 예외가 발생해야 합니다.
     * 의미:
     * 최대 잔고 초과 시 충전 실패 검증
     * 검증:
     * 1. 충전이 거부되고 적절한 예외가 발생하는가?
     * 2. 실제 유저의 포인트가 기존 잔액으로 유지되는가?
     * 3. 이력이 생성되지 않는가?
     */
    @Test
    @DisplayName("8. 최대 잔고를 초과하는 충전 시 예외가 발생하고 이력이 생성되지 않는다")
    void charge_exceedMaxBalance_shouldThrowErrorAndNotCreateHistory() {
        // given - 준비
        long userId = 1L;
        long existingBalance = 900_000L;
        long amountToCharge = 200_000L; // 기존 잔액 + 충전 금액 = 1,100,000원 (최대 보유 한도 1,000,000원 초과)
        
        // 미리 900,000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, existingBalance);
        
        // 예외 발생 전 이력 개수 확인
        List<PointHistory> historiesBefore = pointHistoryTable.selectAllByUserId(userId);
        int historyCountBefore = historiesBefore.size();

        // when & then - 실행 및 예외 검증
        assertThatThrownBy(() -> {
            pointService.charge(userId, amountToCharge);
        })
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("최대 보유 한도");

        // 1. 실제 유저의 포인트가 기존 잔액으로 유지되는지 확인
        UserPoint pointInDb = userPointTable.selectById(userId);
        assertThat(pointInDb.point()).isEqualTo(existingBalance);

        // 2. 이력이 생성되지 않았는지 확인
        List<PointHistory> historiesAfter = pointHistoryTable.selectAllByUserId(userId);
        assertThat(historiesAfter).hasSize(historyCountBefore);
    }


    
    /**
     * 테스트 케이스 9:
     * 충분한 잔액이 있는 유저가 포인트를 사용합니다.
     * 의미:
     * 기능의 가장 기본 단위인 '포인트 사용'하는 로직이 올바르게 동작하는지 확인
     * 검증:
     * 1. 반환된 UserPoint의 포인트가 기존 잔액에서 사용 금액만큼 정확히 차감되었는가?
     * 2. 실제 DB(UserPointTable)에 차감된 금액이 저장되었는가? (상태 기반 검증)
     */
    @Test
    @DisplayName("9. 충분한 잔액이 있는 유저가 포인트를 사용한다 (상태 기반 검증)")
    void use_sufficientBalance_shouldDeductAmount() {
        // given - 준비
        long userId = 1L;
        long initialBalance = 5000L;
        long amountToUse = 2000L;
        // 미리 5000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialBalance);

        // when - 실행
        UserPoint resultPoint = pointService.use(userId, amountToUse);

        // then - 검증
        // 1. 반환값 검증 (5000 - 2000 = 3000)
        assertThat(resultPoint.point()).isEqualTo(3000L);

        // 2. DB 상태 검증 (상태 기반 검증)
        UserPoint pointInDb = userPointTable.selectById(userId);
        assertThat(pointInDb.point()).isEqualTo(3000L);
    }

    /**
     * 테스트 케이스 10:
     * 현재 잔액보다 큰 금액을 사용하려고 할 때 예외가 발생해야 합니다.
     * 의미:
     * 예외 시나리오의 방어 및 비즈니스 규칙 검증 (과제 필수 요구사항)
     * 검증:
     * 1. 잔액 부족 시 적절한 예외가 발생하는가?
     * 2. 실제 유저의 포인트가 기존 잔액으로 유지되는가?
     * 3. 이력이 생성되지 않는가?
     */
    @Test
    @DisplayName("10. 잔액 부족 시 포인트 사용이 실패하고 예외가 발생한다")
    void use_insufficientBalance_shouldThrowError() {
        // given - 준비
        long userId = 1L;
        long existingBalance = 1000L;
        long amountToUse = 2000L; // 잔액보다 큰 금액
        // 미리 1000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, existingBalance);

        // 예외 발생 전 이력 개수 확인
        List<PointHistory> historiesBefore = pointHistoryTable.selectAllByUserId(userId);
        int historyCountBefore = historiesBefore.size();

        // when & then - 실행 및 예외 검증
        assertThatThrownBy(() -> {
            pointService.use(userId, amountToUse);
        })
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("잔액이 부족합니다");

        // 1. 실제 유저의 포인트가 기존 잔액으로 유지되는지 확인
        UserPoint pointInDb = userPointTable.selectById(userId);
        assertThat(pointInDb.point()).isEqualTo(existingBalance);

        // 2. 이력이 생성되지 않았는지 확인
        List<PointHistory> historiesAfter = pointHistoryTable.selectAllByUserId(userId);
        assertThat(historiesAfter).hasSize(historyCountBefore);
    }

    /**
     * 테스트 케이스 11 (0원):
     * 사용 금액이 0원일 경우 예외가 발생해야 합니다.
     * 의미:
     * 예외 시나리오의 방어
     */
    @Test
    @DisplayName("11. 0 포인트를 사용하면 예외가 발생한다")
    void use_zeroAmount_shouldThrowError() {
        // given - 준비
        long userId = 1L;
        long initialBalance = 1000L;
        long amountToUse = 0L;
        // 미리 1000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialBalance);

        // when & then - 실행 및 예외 검증
        assertThatThrownBy(() -> {
            pointService.use(userId, amountToUse);
        })
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("사용 금액은 0보다 커야 합니다");
    }

    /**
     * 테스트 케이스 11 (음수):
     * 사용 금액이 음수일 경우 예외가 발생해야 합니다.
     * 의미:
     * 예외 시나리오의 방어
     */
    @Test
    @DisplayName("11. 음수 포인트를 사용하면 예외가 발생한다")
    void use_negativeAmount_shouldThrowError() {
        // given - 준비
        long userId = 1L;
        long initialBalance = 1000L;
        long amountToUse = -100L;
        // 미리 1000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialBalance);

        // when & then - 실행 및 예외 검증
        assertThatThrownBy(() -> {
            pointService.use(userId, amountToUse);
        })
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("사용 금액은 0보다 커야 합니다");
    }

    /**
     * 테스트 케이스 12:
     * 잔액과 사용 금액이 정확히 일치할 때 잔액이 0원이 되며 성공하는지 확인합니다.
     * 의미:
     * 경계값 테스트로 전액 사용 시나리오 검증
     * 검증:
     * 1. 잔액과 사용 금액이 일치할 때 정확히 0원이 되는가?
     * 2. 실제 DB에 0원이 저장되었는가?
     */
    @Test
    @DisplayName("12. 전액 사용 시 잔액이 0원이 되며 성공한다")
    void use_fullAmount_shouldResultInZeroBalance() {
        // given - 준비
        long userId = 1L;
        long initialBalance = 5000L;
        long amountToUse = 5000L; // 잔액과 동일한 금액
        // 미리 5000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialBalance);

        // when - 실행
        UserPoint resultPoint = pointService.use(userId, amountToUse);

        // then - 검증
        // 1. 반환값 검증 (5000 - 5000 = 0)
        assertThat(resultPoint.point()).isEqualTo(0L);

        // 2. DB 상태 검증 (상태 기반 검증)
        UserPoint pointInDb = userPointTable.selectById(userId);
        assertThat(pointInDb.point()).isEqualTo(0L);
    }

    /**
     * 테스트 케이스 13:
     * 사용 성공 시 PointHistoryTable에 이력이 올바르게 저장되는지 확인합니다.
     * 의미:
     * 사용 성공 시 이력 생성 여부 및 데이터 정확성 검증
     * 검증:
     * 1. 저장된 이력의 userId가 사용 요청한 유저와 일치하는가?
     * 2. 저장된 amount가 사용 요청 금액과 동일한가?
     * 3. TransactionType이 정확히 USE로 기록되었는가?
     * 4. 저장 시점의 타임스탬프(updateMillis)가 유효한가?
     */
    @Test
    @DisplayName("13. 사용 성공 시 포인트 이력이 올바르게 저장된다")
    void use_success_shouldCreateHistory() {
        // given - 준비
        long userId = 1L;
        long initialBalance = 5000L;
        long amountToUse = 2000L;
        // 미리 5000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialBalance);
        long beforeUseTime = System.currentTimeMillis();

        // when - 실행
        pointService.use(userId, amountToUse);

        // then - 검증
        // 1. 이력이 생성되었는지 확인
        List<PointHistory> histories = pointHistoryTable.selectAllByUserId(userId);
        assertThat(histories).hasSize(1);

        // 2. 저장된 이력의 데이터 정확성 검증
        PointHistory history = histories.get(0);
        assertThat(history.userId()).isEqualTo(userId);
        assertThat(history.amount()).isEqualTo(amountToUse);
        assertThat(history.type()).isEqualTo(TransactionType.USE);

        // 3. 타임스탬프가 유효한지 확인 (사용 전 시간 이후여야 함)
        long afterUseTime = System.currentTimeMillis();
        assertThat(history.updateMillis()).isGreaterThanOrEqualTo(beforeUseTime);
        assertThat(history.updateMillis()).isLessThanOrEqualTo(afterUseTime);
    }

    /**
     * 테스트 케이스 14:
     * 사용 실패 시(유효하지 않은 금액 또는 잔액 부족) PointHistoryTable에 이력이 생성되지 않는지 확인합니다.
     * 의미:
     * 사용 실패 시 이력 미생성 검증
     * 검증:
     * 1. 예외 발생 전 이력 개수와 예외 발생 후 이력 개수가 동일한가?
     */
    @Test
    @DisplayName("14. 사용 실패 시 포인트 이력이 생성되지 않는다")
    void use_failure_shouldNotCreateHistory() {
        // given - 준비
        long userId = 1L;
        long initialBalance = 1000L;
        long invalidAmount = 2000L; // 잔액보다 큰 금액 (유효하지 않은 금액)
        // 미리 1000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialBalance);

        // 예외 발생 전 이력 개수 확인
        List<PointHistory> historiesBefore = pointHistoryTable.selectAllByUserId(userId);
        int historyCountBefore = historiesBefore.size();

        // when & then - 실행 및 예외 검증
        assertThatThrownBy(() -> {
            pointService.use(userId, invalidAmount);
        })
        .isInstanceOf(IllegalArgumentException.class);

        // 예외 발생 후 이력 개수 확인 (변화가 없어야 함)
        List<PointHistory> historiesAfter = pointHistoryTable.selectAllByUserId(userId);
        assertThat(historiesAfter).hasSize(historyCountBefore);
    }

    /**
     * 테스트 케이스 15:
     * 특정 유저의 내역 조회 성공
     * 의미:
     * 저장된 여러 건의 충전/사용 내역이 유저별로 정확히 반환되는지 확인합니다.
     * 검증:
     * 1. 반환된 리스트의 크기가 3인지 확인합니다.
     * 2. 각 내역의 타입과 금액이 순서대로 맞는지 확인합니다.
     */
    @Test
    @DisplayName("15. 특정 유저의 내역 조회 성공")
    void history_existingUser_shouldReturnAllHistories() {
        // given - 준비
        long userId = 1L;
        long firstChargeAmount = 1000L;
        long secondChargeAmount = 2000L;
        long useAmount = 1500L;
        
        // 특정 유저가 2번 충전하고 1번 사용한 상태를 만듭니다.
        pointService.charge(userId, firstChargeAmount);
        pointService.charge(userId, secondChargeAmount);
        pointService.use(userId, useAmount);

        // when - 실행
        List<PointHistory> histories = pointService.history(userId);

        // then - 검증
        // 1. 반환된 리스트의 크기가 3인지 확인
        assertThat(histories).hasSize(3);

        // 2. 각 내역의 타입과 금액이 순서대로 맞는지 확인
        // 첫 번째: 충전 1000원
        assertThat(histories.get(0).type()).isEqualTo(TransactionType.CHARGE);
        assertThat(histories.get(0).amount()).isEqualTo(firstChargeAmount);
        assertThat(histories.get(0).userId()).isEqualTo(userId);

        // 두 번째: 충전 2000원
        assertThat(histories.get(1).type()).isEqualTo(TransactionType.CHARGE);
        assertThat(histories.get(1).amount()).isEqualTo(secondChargeAmount);
        assertThat(histories.get(1).userId()).isEqualTo(userId);

        // 세 번째: 사용 1500원
        assertThat(histories.get(2).type()).isEqualTo(TransactionType.USE);
        assertThat(histories.get(2).amount()).isEqualTo(useAmount);
        assertThat(histories.get(2).userId()).isEqualTo(userId);
    }

    /**
     * 테스트 케이스 16:
     * 내역이 없는 유저 조회
     * 의미:
     * 활동 기록이 전혀 없는 유저의 내역을 조회할 때의 안정성을 확인합니다.
     * 검증:
     * 1. 에러가 발생하는 대신 빈 리스트가 반환되는가?
     */
    @Test
    @DisplayName("16. 내역이 없는 유저 조회 시 빈 리스트가 반환된다")
    void history_userWithNoHistory_shouldReturnEmptyList() {
        // given - 준비
        long userId = 99L; // 활동이 없는 유저

        // when - 실행
        List<PointHistory> histories = pointService.history(userId);

        // then - 검증
        // 빈 리스트가 반환되어야 함
        assertThat(histories).isEmpty();
    }

    /**
     * 테스트 케이스 17:
     * 기존 유저의 포인트 조회
     * 의미:
     * 현재 잔액이 정상적으로 반환되는지 확인합니다.
     * 검증:
     * 1. 반환된 UserPoint.point()가 3000인지 확인합니다.
     */
    @Test
    @DisplayName("17. 기존 유저의 포인트 조회")
    void point_existingUser_shouldReturnCurrentBalance() {
        // given - 준비
        long userId = 1L;
        long initialBalance = 3000L;
        // 미리 3000 포인트를 가진 유저를 DB에 저장
        userPointTable.insertOrUpdate(userId, initialBalance);

        // when - 실행
        UserPoint resultPoint = pointService.point(userId);

        // then - 검증
        // 반환된 UserPoint.point()가 3000인지 확인
        assertThat(resultPoint.point()).isEqualTo(3000L);
        assertThat(resultPoint.id()).isEqualTo(userId);
    }

    /**
     * 테스트 케이스 18:
     * 신규 유저의 포인트 조회
     * 의미:
     * DB에 데이터가 없는 신규 유저 조회 시 기본값 처리를 확인합니다.
     * 검증:
     * 1. 0 포인트를 가진 UserPoint 객체가 반환되어야 합니다 (기존 UserPointTable.selectById의 기본 동작 활용).
     */
    @Test
    @DisplayName("18. 신규 유저의 포인트 조회 시 0 포인트가 반환된다")
    void point_newUser_shouldReturnZeroBalance() {
        // given - 준비
        long userId = 999L; // 신규 유저 (DB에 데이터 없음)

        // when - 실행
        UserPoint resultPoint = pointService.point(userId);

        // then - 검증
        // 0 포인트를 가진 UserPoint 객체가 반환되어야 함
        assertThat(resultPoint.point()).isEqualTo(0L);
        assertThat(resultPoint.id()).isEqualTo(userId);
    }
}