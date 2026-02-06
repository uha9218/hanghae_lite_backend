package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PointService {

    private final UserPointTable userPointTable;
    private final PointHistoryTable pointHistoryTable;

    // 생성자를 통해 의존성을 주입받습니다.
    public PointService(UserPointTable userPointTable, PointHistoryTable pointHistoryTable) {
        this.userPointTable = userPointTable;
        this.pointHistoryTable = pointHistoryTable;
    }

    /**
     * 포인트를 충전합니다.
     */
    public UserPoint charge(long userId, long amount) {
        // 기존 포인트 조회
        UserPoint existingUserPoint = userPointTable.selectById(userId);
        long existingBalance = existingUserPoint.point();
        
        // 검증 수행
        validateCharge(amount, existingBalance);
        
        // 포인트 업데이트
        long newBalance = existingBalance + amount;
        UserPoint updatedUserPoint = userPointTable.insertOrUpdate(userId, newBalance);
        
        // 충전 이력 저장
        pointHistoryTable.insert(userId, amount, TransactionType.CHARGE, System.currentTimeMillis());
        
        return updatedUserPoint;
    }
    
    /**
     * 충전에 대한 검증을 수행합니다.
     * 
     * @param amount 충전 금액
     * @param existingBalance 기존 잔액
     * @throws IllegalArgumentException 검증 실패 시
     */
    private void validateCharge(long amount, long existingBalance) {
        // 입력 검증: 충전 금액이 0 이하인 경우
        if (amount <= 0) {
            throw new IllegalArgumentException("충전 금액은 0보다 커야 합니다");
        }
        
        // 입력 검증: 충전 금액이 최대 충전 금액(1,000,000원)을 초과하는 경우
        long maxChargeAmount = 1_000_000L;
        if (amount > maxChargeAmount) {
            throw new IllegalArgumentException("충전 금액은 최대 " + maxChargeAmount + "원까지 가능합니다");
        }
        
        // 최대 보유 한도 검증: 기존 잔액 + 충전 금액이 최대 보유 한도(1,000,000원)를 초과하는 경우
        long maxBalance = 1_000_000L;
        long newBalance = existingBalance + amount;
        if (newBalance > maxBalance) {
            throw new IllegalArgumentException("최대 보유 한도(" + maxBalance + "원)를 초과할 수 없습니다");
        }
    }

    /**
     * 포인트를 사용합니다.
     */
    public UserPoint use(long userId, long amount) {
        // 기존 포인트 조회
        UserPoint existingUserPoint = userPointTable.selectById(userId);
        long existingBalance = existingUserPoint.point();
        
        // 검증 수행
        validateUse(amount, existingBalance);
        
        // 포인트 차감
        long newBalance = existingBalance - amount;
        UserPoint updatedUserPoint = userPointTable.insertOrUpdate(userId, newBalance);
        
        // 사용 이력 저장
        pointHistoryTable.insert(userId, amount, TransactionType.USE, System.currentTimeMillis());
        
        return updatedUserPoint;
    }
    
    /**
     * 사용에 대한 검증을 수행합니다.
     * 
     * @param amount 사용 금액
     * @param existingBalance 기존 잔액
     * @throws IllegalArgumentException 검증 실패 시
     */
    private void validateUse(long amount, long existingBalance) {
        // 입력 검증: 사용 금액이 0 이하인 경우
        if (amount <= 0) {
            throw new IllegalArgumentException("사용 금액은 0보다 커야 합니다");
        }
        
        // 잔액 부족 검증: 기존 잔액보다 사용 금액이 큰 경우
        if (existingBalance < amount) {
            throw new IllegalArgumentException("잔액이 부족합니다");
        }
    }

    /**
     * 특정 유저의 포인트 충전/이용 내역을 조회합니다.
     * (아직 로직이 구현되지 않은 상태)
     */
    public List<PointHistory> history(long userId) {
        // TDD의 RED -> GREEN 단계로 가기 위해 우선 컴파일만 되도록 임시값을 반환합니다.
        // 이 상태로 테스트를 돌리면 모든 케이스는 실패(RED)할 것입니다.
        return List.of();
    }

    /**
     * 특정 유저의 포인트를 조회합니다.
     * (아직 로직이 구현되지 않은 상태)
     */
    public UserPoint point(long userId) {
        // TDD의 RED -> GREEN 단계로 가기 위해 우선 컴파일만 되도록 임시값을 반환합니다.
        // 이 상태로 테스트를 돌리면 모든 케이스는 실패(RED)할 것입니다.
        return UserPoint.empty(userId);
    }
}