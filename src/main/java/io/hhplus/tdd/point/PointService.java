package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.springframework.stereotype.Service;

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
     * (아직 로직이 구현되지 않은 상태)
     */
    public UserPoint charge(long userId, long amount) {
        // TDD의 RED -> GREEN 단계로 가기 위해 우선 컴파일만 되도록 임시값을 반환합니다.
        // 이 상태로 테스트를 돌리면 1, 2번 케이스는 실패(RED)할 것입니다.
        return UserPoint.empty(userId); 
    }
}