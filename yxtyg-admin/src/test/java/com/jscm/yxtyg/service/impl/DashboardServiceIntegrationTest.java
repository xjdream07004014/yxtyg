package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.service.DashboardService;
import com.jscm.yxtyg.vo.DashboardVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 看板服务集成测试
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Transactional
@Rollback
class DashboardServiceIntegrationTest {

    @Autowired
    private DashboardService dashboardService;

    @Test
    void getOverview_defaultMonth_returnsData() {
        DashboardVO vo = dashboardService.getOverview(null);
        assertNotNull(vo);
        assertNotNull(vo.getMonth());
        assertNotNull(vo.getStatistics());
        assertNotNull(vo.getStatistics().getDemand());
        assertNotNull(vo.getStatistics().getReview());
        assertNotNull(vo.getStatistics().getTraining());
    }

    @Test
    void getOverview_specificMonth_returnsCorrectData() {
        DashboardVO vo = dashboardService.getOverview("202605");
        assertNotNull(vo);
        assertEquals("202605", vo.getMonth());

        DashboardVO.ItemStatistics demand = vo.getStatistics().getDemand();
        assertEquals(6, demand.getStandard());
        assertTrue(demand.getTotalCount() >= 0);
        assertTrue(demand.getReachedCount() >= 0);
        assertNotNull(demand.getRanking());
        assertNotNull(demand.getUnreachedCities());
    }

    @Test
    void getOverview_noDataMonth_allZero() {
        DashboardVO vo = dashboardService.getOverview("202001");
        assertNotNull(vo);
        assertEquals("202001", vo.getMonth());

        // 所有地市 count 应为 0，全部未达标
        for (DashboardVO.CityCount cc : vo.getStatistics().getDemand().getRanking()) {
            assertEquals(0, cc.getCount());
            assertFalse(cc.getReached());
        }
        for (DashboardVO.CityCount cc : vo.getStatistics().getReview().getRanking()) {
            assertEquals(0, cc.getCount());
            assertFalse(cc.getReached());
        }
        for (DashboardVO.CityCount cc : vo.getStatistics().getTraining().getRanking()) {
            assertEquals(0, cc.getCount());
            assertFalse(cc.getReached());
        }
    }

    @Test
    void getOverview_demandStandardIs6() {
        DashboardVO vo = dashboardService.getOverview("202605");
        assertEquals(6, vo.getStatistics().getDemand().getStandard());
    }

    @Test
    void getOverview_reviewStandardIs2() {
        DashboardVO vo = dashboardService.getOverview("202605");
        assertEquals(2, vo.getStatistics().getReview().getStandard());
    }

    @Test
    void getOverview_trainingStandardIs50() {
        DashboardVO vo = dashboardService.getOverview("202605");
        assertEquals(50, vo.getStatistics().getTraining().getStandard());
    }

    @Test
    void getOverview_rankingIsSortedDesc() {
        DashboardVO vo = dashboardService.getOverview("202605");
        // 验证排行榜按 count 降序排列
        for (String type : new String[]{"demand", "review", "training"}) {
            DashboardVO.ItemStatistics stats;
            switch (type) {
                case "demand": stats = vo.getStatistics().getDemand(); break;
                case "review": stats = vo.getStatistics().getReview(); break;
                case "training": stats = vo.getStatistics().getTraining(); break;
                default: throw new IllegalStateException();
            }
            for (int i = 0; i < stats.getRanking().size() - 1; i++) {
                int current = stats.getRanking().get(i).getCount();
                int next = stats.getRanking().get(i + 1).getCount();
                assertTrue(current >= next, type + " 排行榜应按数量降序排列");
            }
        }
    }
}
