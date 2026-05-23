package com.jscm.yxtyg.service.impl;

import com.jscm.yxtyg.dto.ExperimenterExcelDTO;
import com.jscm.yxtyg.entity.Experimenter;
import com.jscm.yxtyg.exception.BusinessException;
import com.jscm.yxtyg.mapper.ExperimenterMapper;
import com.jscm.yxtyg.service.ExperimenterLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 体验官服务实现类单元测试
 *
 * 测试策略：
 * - 核心业务逻辑（校验规则）使用 Mockito 纯单元测试
 * - 涉及 MyBatis-Plus Lambda 操作的方法（如接口人互斥）需集成测试
 *
 * 当前测试覆盖：
 * ✅ saveExperimenter 的输入校验（姓名、电话、邮箱、必填）
 * ✅ saveExperimenter 的新增/编辑成功路径
 * ✅ deleteExperimenter 的记录不存在校验
 * ✅ importExperimenters 的逐行校验和结果统计
 * ⚠️ setContact 的接口人互斥逻辑（需集成测试，见文档说明）
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("体验官管理服务单元测试")
class ExperimenterServiceImplTest {

    @InjectMocks
    private ExperimenterServiceImpl experimenterService;

    @Mock
    private ExperimenterMapper experimenterMapper;

    @Mock
    private ExperimenterLogServiceImpl experimenterLogService;

    @BeforeEach
    void setUp() {
        // 注入 mock 的 baseMapper（MyBatis-Plus ServiceImpl 内部依赖）
        ReflectionTestUtils.setField(experimenterService, "baseMapper", experimenterMapper);
    }

    // ==================== saveExperimenter - 校验测试 ====================

    @Test
    @DisplayName("保存-失败：姓名为空")
    void saveExperimenter_fail_nameEmpty() {
        Experimenter e = createValidExperimenter(null, "", "13800138001", "南京");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.saveExperimenter(e, "admin"));

        assertEquals("姓名不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：地市为空")
    void saveExperimenter_fail_cityEmpty() {
        Experimenter e = createValidExperimenter(null, "张三", "13800138001", "");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.saveExperimenter(e, "admin"));

        assertEquals("地市不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：姓名非中文")
    void saveExperimenter_fail_nameNotChinese() {
        Experimenter e = createValidExperimenter(null, "abc123", "13800138001", "南京");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.saveExperimenter(e, "admin"));

        assertEquals("姓名必须是中文汉字", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：电话格式错误（不足11位）")
    void saveExperimenter_fail_phoneFormat_short() {
        Experimenter e = createValidExperimenter(null, "张三", "123", "南京");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.saveExperimenter(e, "admin"));

        assertEquals("手机号必须是11位有效手机号", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：电话格式错误（不以1开头）")
    void saveExperimenter_fail_phoneFormat_notStartWith1() {
        Experimenter e = createValidExperimenter(null, "张三", "23800138001", "南京");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.saveExperimenter(e, "admin"));

        assertEquals("手机号必须是11位有效手机号", ex.getMessage());
    }

    @Test
    @DisplayName("保存-失败：邮箱格式错误")
    void saveExperimenter_fail_emailFormat() {
        Experimenter e = createValidExperimenter(null, "张三", "13800138001", "南京");
        e.setEmail("invalid-email");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.saveExperimenter(e, "admin"));

        assertEquals("邮箱格式不正确", ex.getMessage());
    }

    // ==================== saveExperimenter - 成功路径 ====================

    @Test
    @DisplayName("保存-成功：新增体验官")
    void saveExperimenter_add_success() {
        Experimenter e = createValidExperimenter(null, "张三", "13800138001", "南京");

        when(experimenterMapper.selectCount(any())).thenReturn(0L);
        when(experimenterMapper.insert(any())).thenReturn(1);

        assertDoesNotThrow(() -> experimenterService.saveExperimenter(e, "admin"));

        verify(experimenterLogService, times(1)).logAdd(any(Experimenter.class), eq("admin"));
    }

    @Test
    @DisplayName("保存-成功：编辑体验官，排除自身查重")
    void saveExperimenter_update_success() {
        Experimenter e = createValidExperimenter(1L, "张三修改", "13800138002", "南京");

        when(experimenterMapper.selectCount(any())).thenReturn(0L);
        when(experimenterMapper.updateById(any())).thenReturn(1);

        assertDoesNotThrow(() -> experimenterService.saveExperimenter(e, "admin"));

        verify(experimenterLogService, times(1)).logUpdate(any(Experimenter.class), eq("admin"));
    }

    @Test
    @DisplayName("保存-成功：电话为空时不触发格式校验和判重")
    void saveExperimenter_success_phoneEmpty() {
        Experimenter e = createValidExperimenter(null, "张三", null, "南京");

        when(experimenterMapper.insert(any())).thenReturn(1);

        assertDoesNotThrow(() -> experimenterService.saveExperimenter(e, "admin"));
    }

    @Test
    @DisplayName("保存-成功：邮箱为空时不触发格式校验")
    void saveExperimenter_success_emailEmpty() {
        Experimenter e = createValidExperimenter(null, "张三", "13800138001", "南京");
        e.setEmail(null);

        when(experimenterMapper.selectCount(any())).thenReturn(0L);
        when(experimenterMapper.insert(any())).thenReturn(1);

        assertDoesNotThrow(() -> experimenterService.saveExperimenter(e, "admin"));
    }

    // ==================== saveExperimenter - 电话判重 ====================

    @Test
    @DisplayName("保存-失败：新增时电话已存在")
    void saveExperimenter_fail_phoneDuplicate_add() {
        Experimenter e = createValidExperimenter(null, "张三", "13800138001", "南京");

        when(experimenterMapper.selectOne(any())).thenReturn(new Experimenter());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.saveExperimenter(e, "admin"));

        assertTrue(ex.getMessage().contains("该手机号已存在"));
    }

    @Test
    @DisplayName("保存-成功：编辑时电话与自身相同不触发判重")
    void saveExperimenter_success_phoneSameAsSelf() {
        Experimenter e = createValidExperimenter(1L, "张三", "13800138001", "南京");

        // 编辑时排除自身，返回 0 表示不重复
        when(experimenterMapper.selectCount(any())).thenReturn(0L);
        when(experimenterMapper.updateById(any())).thenReturn(1);

        assertDoesNotThrow(() -> experimenterService.saveExperimenter(e, "admin"));
    }

    // ==================== deleteExperimenter - 校验测试 ====================

    @Test
    @DisplayName("删除-失败：记录不存在")
    void deleteExperimenter_fail_notFound() {
        when(experimenterMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.deleteExperimenter(999L, "admin"));

        assertEquals("体验官不存在", ex.getMessage());
        verify(experimenterMapper, never()).deleteById(any());
    }

    // ==================== importExperimenters 测试 ====================

    @Test
    @DisplayName("批量导入-全部成功（2条）")
    void importExperimenters_allSuccess() {
        List<ExperimenterExcelDTO> list = Arrays.asList(
                createExcelDTO("南京", "张三", "13800138001"),
                createExcelDTO("苏州", "李四", "13800138002")
        );

        when(experimenterMapper.selectCount(any())).thenReturn(0L);
        when(experimenterMapper.insert(any())).thenReturn(1);

        String result = experimenterService.importExperimenters(list, "admin");

        assertTrue(result.contains("成功2条"), "预期成功2条，实际结果：" + result);
        assertTrue(result.contains("失败0条"), "预期失败0条，实际结果：" + result);
        verify(experimenterLogService, times(1)).logBatchAdd(anyList(), eq("admin"));
    }

    @Test
    @DisplayName("批量导入-部分失败：电话格式错误")
    void importExperimenters_partialFail_phoneFormat() {
        List<ExperimenterExcelDTO> list = Arrays.asList(
                createExcelDTO("南京", "张三", "13800138001"),
                createExcelDTO("苏州", "李四", "123")
        );

        when(experimenterMapper.selectCount(any())).thenReturn(0L);
        when(experimenterMapper.insert(any())).thenReturn(1);

        String result = experimenterService.importExperimenters(list, "admin");

        assertTrue(result.contains("成功1条"), "预期成功1条，实际结果：" + result);
        assertTrue(result.contains("失败1条"), "预期失败1条，实际结果：" + result);
        assertTrue(result.contains("手机号"), "预期包含手机号错误提示，实际结果：" + result);
    }

    @Test
    @DisplayName("批量导入-失败：地市为空")
    void importExperimenters_fail_cityEmpty() {
        List<ExperimenterExcelDTO> list = Collections.singletonList(
                createExcelDTO("", "张三", "13800138001")
        );

        String result = experimenterService.importExperimenters(list, "admin");

        assertTrue(result.contains("成功0条"), "预期成功0条，实际结果：" + result);
        assertTrue(result.contains("失败1条"), "预期失败1条，实际结果：" + result);
        assertTrue(result.contains("地市不能为空"), "预期地市不能为空提示，实际结果：" + result);
    }

    @Test
    @DisplayName("批量导入-失败：姓名为空")
    void importExperimenters_fail_nameEmpty() {
        List<ExperimenterExcelDTO> list = Collections.singletonList(
                createExcelDTO("南京", "", "13800138001")
        );

        String result = experimenterService.importExperimenters(list, "admin");

        assertTrue(result.contains("成功0条"), "预期成功0条，实际结果：" + result);
        assertTrue(result.contains("失败1条"), "预期失败1条，实际结果：" + result);
        assertTrue(result.contains("姓名不能为空"), "预期姓名不能为空提示，实际结果：" + result);
    }

    @Test
    @DisplayName("批量导入-失败：电话为空")
    void importExperimenters_fail_phoneEmpty() {
        List<ExperimenterExcelDTO> list = Collections.singletonList(
                createExcelDTO("南京", "张三", "")
        );

        String result = experimenterService.importExperimenters(list, "admin");

        assertTrue(result.contains("成功0条"), "预期成功0条，实际结果：" + result);
        assertTrue(result.contains("失败1条"), "预期失败1条，实际结果：" + result);
        assertTrue(result.contains("电话不能为空"), "预期电话不能为空提示，实际结果：" + result);
    }

    @Test
    @DisplayName("批量导入-失败：姓名非中文")
    void importExperimenters_fail_nameNotChinese() {
        List<ExperimenterExcelDTO> list = Collections.singletonList(
                createExcelDTO("南京", "abc", "13800138001")
        );

        String result = experimenterService.importExperimenters(list, "admin");

        assertTrue(result.contains("成功0条"), "预期成功0条，实际结果：" + result);
        assertTrue(result.contains("失败1条"), "预期失败1条，实际结果：" + result);
        assertTrue(result.contains("姓名"), "预期包含姓名错误提示，实际结果：" + result);
    }

    @Test
    @DisplayName("批量导入-失败：电话重复")
    void importExperimenters_fail_phoneDuplicate() {
        List<ExperimenterExcelDTO> list = Collections.singletonList(
                createExcelDTO("南京", "张三", "13800138001")
        );

        Experimenter existing = new Experimenter();
        existing.setPhone("13800138001");
        when(experimenterMapper.selectList(any())).thenReturn(Collections.singletonList(existing));

        String result = experimenterService.importExperimenters(list, "admin");

        assertTrue(result.contains("成功0条"), "预期成功0条，实际结果：" + result);
        assertTrue(result.contains("失败1条"), "预期失败1条，实际结果：" + result);
        assertTrue(result.contains("手机号"), "预期包含手机号重复提示，实际结果：" + result);
    }

    @Test
    @DisplayName("批量导入-空数据")
    void importExperimenters_emptyList() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> experimenterService.importExperimenters(Collections.emptyList(), "admin"));

        assertEquals("导入数据不能为空", ex.getMessage());
    }

    // ==================== 辅助方法 ====================

    private Experimenter createValidExperimenter(Long id, String name, String phone, String city) {
        Experimenter e = new Experimenter();
        e.setId(id);
        e.setName(name);
        e.setPhone(phone);
        e.setCity(city);
        e.setEmail("");
        e.setRole("");
        e.setRemark("");
        e.setIsContact(0);
        return e;
    }

    private ExperimenterExcelDTO createExcelDTO(String city, String name, String phone) {
        ExperimenterExcelDTO dto = new ExperimenterExcelDTO();
        dto.setCity(city);
        dto.setName(name);
        dto.setPhone(phone);
        dto.setEmail("");
        dto.setRole("");
        dto.setRemark("");
        return dto;
    }
}
