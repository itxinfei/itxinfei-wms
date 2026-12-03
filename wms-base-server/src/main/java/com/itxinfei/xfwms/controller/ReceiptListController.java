package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.entity.GoodsEntity;
import com.itxinfei.xfwms.entity.ReceiptListEntity;
import com.itxinfei.xfwms.service.GoodsService;
import com.itxinfei.xfwms.service.ReceiptListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 入库单明细
 */
@Slf4j
@RestController
@RequestMapping("/receiptList")
@Tag(name = "入库单明细")
public class ReceiptListController extends BaseController {

    private final ReceiptListService receiptListService;
    private final GoodsService goodsService;

    public ReceiptListController(ReceiptListService receiptListService, GoodsService goodsService) {
        this.receiptListService = receiptListService;
        this.goodsService = goodsService;
    }

    @Operation(summary = "新增入库单明细")
    @PostMapping
    public R<ReceiptListEntity> save(@RequestBody ReceiptListEntity data) {
        receiptListService.save(data);
        return success(data);
    }

    @Operation(summary = "修改入库单明细")
    @PutMapping
    public R<Void> update(@RequestBody ReceiptListEntity data) {
        receiptListService.updateById(data);
        return success();
    }

    @Operation(summary = "删除入库单明细")
    @DeleteMapping
    public R<Void> delete(@RequestParam Map<String, Object> data) {
        Object ids = data.get("ids") != null ? data.get("ids") : data.get("id");
        if (ids == null) {
            return success();
        }
        if (ids instanceof List<?> list) {
            List<Long> idList = list.stream().map(item -> Long.valueOf(String.valueOf(item))).toList();
            receiptListService.removeByIds(idList);
        } else {
            receiptListService.removeById(Long.valueOf(String.valueOf(ids)));
        }
        return success();
    }

    @Operation(summary = "全部入库单明细")
    @GetMapping("/list")
    public R<List<ReceiptListEntity>> list(@RequestParam Map<String, Object> data) {
        return success(receiptListService.list(data));
    }

    @Operation(summary = "入库单明细详情")
    @GetMapping("/{id}")
    public R<ReceiptListEntity> get(@PathVariable Long id) {
        return success(requireFound(receiptListService.getById(id)));
    }

    @Operation(summary = "按主单汇总")
    @GetMapping("/sum/{masterId}")
    public R<Map<String, Object>> sum(@PathVariable Long masterId) {
        List<ReceiptListEntity> lists = receiptListService.lambdaQuery()
                .eq(ReceiptListEntity::getMasterId, masterId).list();
        int planNum = 0;
        int receivedNum = 0;
        for (ReceiptListEntity item : lists) {
            planNum += item.getPlanNum() == null ? 0 : item.getPlanNum();
            receivedNum += item.getReceivedNum() == null ? 0 : item.getReceivedNum();
        }
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("planNum", planNum);
        result.put("receivedNum", receivedNum);
        return success(result);
    }

    @Operation(summary = "分页查询入库单明细")
    @GetMapping("/page")
    public R<IPage<ReceiptListEntity>> page(@RequestParam Map<String, Object> data) {
        Page<ReceiptListEntity> page = getPage();
        IPage<ReceiptListEntity> result = receiptListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "分页查询入库单明细（按主单）")
    @GetMapping("/pageDetail")
    public R<Page<ReceiptListEntity>> pageDetail(@RequestParam Map<String, Object> data) {
        Page<ReceiptListEntity> page = getPage();
        IPage<ReceiptListEntity> result = receiptListService.page(page, data);
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "按主单查询明细")
    @GetMapping("/masterId")
    public R<List<ReceiptListEntity>> masterId(@RequestParam Long masterId) {
        return success(receiptListService.lambdaQuery()
                .eq(ReceiptListEntity::getMasterId, masterId)
                .orderByAsc(ReceiptListEntity::getId)
                .list());
    }

    @Operation(summary = "按主单删除明细")
    @DeleteMapping("/masterId")
    public R<Void> deleteByMasterId(@RequestParam Long masterId) {
        receiptListService.lambdaUpdate()
                .eq(ReceiptListEntity::getMasterId, masterId)
                .remove();
        return success();
    }

    @Operation(summary = "按货品查询已入库明细")
    @GetMapping("/goodsIds")
    public R<List<ReceiptListEntity>> goodsIds(@RequestParam List<Long> goodsIds) {
        return success(receiptListService.lambdaQuery()
                .in(ReceiptListEntity::getGoodsId, goodsIds)
                .list());
    }

    @Operation(summary = "批量保存明细")
    @PostMapping("/batch")
    public R<Void> batch(@RequestBody JsonNode body) {
        if (body == null || body.isNull() || body.isMissingNode()) {
            throw new BizException("明细不能为空");
        }
        // 老后台按 {masterId, goodsIds} 调用，新调用方也可直接提交明细数组
        if (body.isArray()) {
            List<ReceiptListEntity> lists = new ArrayList<>();
            for (JsonNode item : body) {
                ReceiptListEntity entity = new ReceiptListEntity();
                entity.setMasterId(item.path("masterId").asLong());
                entity.setGoodsId(item.path("goodsId").asLong());
                entity.setGoodsCode(item.path("goodsCode").asString(null));
                entity.setGoodsName(item.path("goodsName").asString(null));
                entity.setPlanNum(item.path("planNum").asInt(0));
                entity.setReceivedNum(item.path("receivedNum").asInt(0));
                entity.setDamagedNum(item.path("damagedNum").asInt(0));
                entity.setBatchNo(item.path("batchNo").asString(null));
                entity.setRemark(item.path("remark").asString(null));
                lists.add(entity);
            }
            if (lists.isEmpty()) {
                throw new BizException("明细不能为空");
            }
            receiptListService.saveBatch(lists);
            return success();
        }
        Long masterId = body.path("masterId").asLong();
        if (masterId <= 0) {
            throw new BizException("入库单不能为空");
        }
        List<Long> goodsIds = new ArrayList<>();
        for (JsonNode item : body.path("goodsIds")) {
            long id = item.asLong();
            if (id > 0) {
                goodsIds.add(id);
            }
        }
        if (goodsIds.isEmpty()) {
            throw new BizException("请选择货品");
        }
        List<ReceiptListEntity> lists = new ArrayList<>();
        Map<Long, GoodsEntity> goodsMap = new HashMap<>();
        for (GoodsEntity goods : goodsService.listByIds(goodsIds)) {
            goodsMap.put(goods.getId(), goods);
        }
        if (goodsMap.isEmpty()) {
            throw new BizException("货品不存在");
        }
        for (Long goodsId : goodsIds) {
            GoodsEntity goods = goodsMap.get(goodsId);
            if (goods == null) {
                continue;
            }
            ReceiptListEntity item = new ReceiptListEntity();
            item.setMasterId(masterId);
            item.setGoodsId(goods.getId());
            item.setGoodsCode(goods.getCode());
            item.setGoodsName(goods.getName());
            item.setPlanNum(0);
            item.setReceivedNum(0);
            item.setDamagedNum(0);
            lists.add(item);
        }
        if (lists.isEmpty()) {
            throw new BizException("没有可添加的货品");
        }
        receiptListService.saveBatch(lists);
        return success();
    }

    @Operation(summary = "Excel批量导入入库明细")
    @PostMapping("/import")
    public R<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file,
                                              @RequestParam Long masterId) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择 Excel 文件");
        }
        if (masterId == null || masterId <= 0) {
            throw new BizException("入库单不能为空");
        }
        ImportParse parsed = parseImportFile(file);
        List<ImportRow> rows = parsed.rows();
        List<String> errors = parsed.errors();

        List<String> codes = rows.stream().map(ImportRow::code).distinct().toList();
        Map<String, GoodsEntity> goodsMap = new HashMap<>();
        if (!codes.isEmpty()) {
            for (GoodsEntity goods : goodsService.lambdaQuery()
                    .in(GoodsEntity::getCode, codes).list()) {
                goodsMap.putIfAbsent(goods.getCode(), goods);
            }
        }

        List<ReceiptListEntity> lists = new ArrayList<>();
        for (ImportRow row : rows) {
            GoodsEntity goods = goodsMap.get(row.code());
            if (goods == null) {
                errors.add("第 " + row.rowNum() + " 行：货品编码不存在 " + row.code());
                continue;
            }
            ReceiptListEntity item = new ReceiptListEntity();
            item.setMasterId(masterId);
            item.setGoodsId(goods.getId());
            item.setGoodsCode(goods.getCode());
            item.setGoodsName(goods.getName());
            item.setPlanNum(row.planNum());
            item.setReceivedNum(0);
            item.setDamagedNum(0);
            item.setBatchNo(row.batchNo() == null || row.batchNo().isEmpty() ? null : row.batchNo());
            item.setProduceDate(row.produceDate());
            item.setExpireDate(row.expireDate());
            item.setRemark(row.remark());
            lists.add(item);
        }
        if (!lists.isEmpty()) {
            receiptListService.saveBatch(lists);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", lists.size());
        result.put("failCount", errors.size());
        result.put("errors", errors);
        return success(result);
    }

    @Operation(summary = "Excel导入明细预览")
    @PostMapping("/importPreview")
    public R<Map<String, Object>> importPreview(@RequestParam("file") MultipartFile file) {
        ImportParse parsed = parseImportFile(file);
        List<ImportRow> rows = parsed.rows();
        List<String> errors = parsed.errors();
        List<String> codes = rows.stream().map(ImportRow::code).distinct().toList();
        Map<String, GoodsEntity> goodsMap = new HashMap<>();
        if (!codes.isEmpty()) {
            for (GoodsEntity goods : goodsService.lambdaQuery()
                    .in(GoodsEntity::getCode, codes).list()) {
                goodsMap.putIfAbsent(goods.getCode(), goods);
            }
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (ImportRow row : rows) {
            GoodsEntity goods = goodsMap.get(row.code());
            if (goods == null) {
                errors.add("第 " + row.rowNum() + " 行：货品编码不存在 " + row.code());
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("goodsId", goods.getId());
            item.put("goodsCode", goods.getCode());
            item.put("goodsName", goods.getName());
            item.put("planNum", row.planNum());
            item.put("batchNo", row.batchNo());
            item.put("produceDate", row.produceDate());
            item.put("expireDate", row.expireDate());
            item.put("remark", row.remark());
            items.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", items.size());
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put("rows", items);
        return success(result);
    }

    private ImportParse parseImportFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择 Excel 文件");
        }
        if (file.getSize() > 50L * 1024 * 1024) {
            throw new BizException("文件不能超过 50MB");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
            throw new BizException("仅支持 xlsx/xls 文件");
        }
        List<ImportRow> rows = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) {
                throw new BizException("Excel 内容为空");
            }
            Map<String, Integer> headers = readHeaders(sheet.getRow(0));
            int codeIndex = headerIndex(headers, "货品编码", "编码", "SKU");
            int numIndex = headerIndex(headers, "计划数量", "到货数量", "数量");
            if (codeIndex < 0 || numIndex < 0) {
                throw new BizException("模板缺少必填列：货品编码、计划数量");
            }
            int batchIndex = headerIndex(headers, "批次号", "批次");
            int produceIndex = headerIndex(headers, "生产日期");
            int expireIndex = headerIndex(headers, "过期日期");
            int remarkIndex = headerIndex(headers, "备注");
            DataFormatter formatter = new DataFormatter();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String code = cellText(row.getCell(codeIndex), formatter);
                String numText = cellText(row.getCell(numIndex), formatter);
                String remark = remarkIndex < 0 ? null : cellText(row.getCell(remarkIndex), formatter);
                if (code.isEmpty() && numText.isEmpty() && (remark == null || remark.isEmpty())) {
                    continue;
                }
                try {
                    if (code.isEmpty()) {
                        throw new IllegalArgumentException("货品编码为空");
                    }
                    if (numText.isEmpty()) {
                        throw new IllegalArgumentException("计划数量为空");
                    }
                    int planNum;
                    try {
                        planNum = Integer.parseInt(numText.replace(",", "").trim());
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("计划数量不是整数");
                    }
                    if (planNum < 0) {
                        throw new IllegalArgumentException("计划数量不能为负数");
                    }
                    String batchNo = batchIndex < 0 ? null : cellText(row.getCell(batchIndex), formatter);
                    LocalDate produceDate = produceIndex < 0 ? null : cellDate(row.getCell(produceIndex), formatter);
                    LocalDate expireDate = expireIndex < 0 ? null : cellDate(row.getCell(expireIndex), formatter);
                    rows.add(new ImportRow(i + 1, code, planNum, batchNo, produceDate, expireDate, remark));
                } catch (IllegalArgumentException e) {
                    errors.add("第 " + (i + 1) + " 行：" + e.getMessage());
                }
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("解析入库明细 Excel 失败", e);
            throw new BizException("Excel 解析失败，请使用模板重新导入");
        }
        return new ImportParse(rows, errors);
    }

    private record ImportParse(List<ImportRow> rows, List<String> errors) {
    }

    private record ImportRow(int rowNum, String code, int planNum, String batchNo,
                             LocalDate produceDate, LocalDate expireDate, String remark) {
    }

    private Map<String, Integer> readHeaders(Row header) {
        Map<String, Integer> result = new HashMap<>();
        if (header == null) {
            return result;
        }
        DataFormatter formatter = new DataFormatter();
        for (int i = 0; i < header.getLastCellNum(); i++) {
            String name = cellText(header.getCell(i), formatter);
            if (!name.isEmpty()) {
                result.put(name, i);
            }
        }
        return result;
    }

    private int headerIndex(Map<String, Integer> headers, String... names) {
        for (String name : names) {
            Integer index = headers.get(name);
            if (index != null) {
                return index;
            }
        }
        return -1;
    }

    private String cellText(Cell cell, DataFormatter formatter) {
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private LocalDate cellDate(Cell cell, DataFormatter formatter) {
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate();
            }
        }
        String text = formatter.formatCellValue(cell).trim();
        if (text.isEmpty()) {
            return null;
        }
        for (String pattern : new String[]{"yyyy-MM-dd", "yyyy/MM/dd", "yyyy.MM.dd", "yyyy-M-d", "yyyy/M/d"}) {
            try {
                return LocalDate.parse(text, DateTimeFormatter.ofPattern(pattern));
            } catch (Exception ignored) {
                // try next pattern
            }
        }
        throw new IllegalArgumentException("日期格式应为 yyyy-MM-dd");
    }
}
