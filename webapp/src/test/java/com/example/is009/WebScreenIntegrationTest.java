package com.example.is009;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WebScreenIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginPageFormAuthenticationAndAllStaticAssetsWork() throws Exception {
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Toàn chuỗi (9 NT)")));

        mockMvc.perform(formLogin("/auth/login")
                        .user("email", "qt01@nhathuoc.vn")
                        .password("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        mockMvc.perform(formLogin("/auth/login")
                        .user("email", "qt01@nhathuoc.vn")
                        .password("password", "wrong-pass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login?error=true"));

        // Verify all 22 static CSS & JS assets resolve 200 OK
        String[] assets = {
                "/css/app.css",
                "/js/common/app.js",
                "/js/common/barcode-scanner.js",
                "/js/common/ean13-validator.js",
                "/js/banhang/pos.js",
                "/js/banhang/lich-su.js",
                "/js/canhbao/canh-bao.js",
                "/js/donthuoc/don-thuoc.js",
                "/js/khachhang/khach-hang.js",
                "/js/kho/dinh-muc.js",
                "/js/kho/duyet-phieu.js",
                "/js/kho/in-tem.js",
                "/js/kho/nhap-kho.js",
                "/js/kho/phieu-kho.js",
                "/js/thongke/cau-hinh.js",
                "/js/thongke/danh-muc-chuoi.js",
                "/js/thongke/dashboard-chuoi.js",
                "/js/thongke/dashboard-nha-thuoc.js",
                "/js/thongke/doi-soat.js",
                "/js/thongke/nguoi-dung.js",
                "/js/thuoc/danh-muc-thuoc.js",
                "/js/thuoc/tra-cuu.js"
        };
        for (String asset : assets) {
            mockMvc.perform(get(asset)).andExpect(status().isOk());
        }
    }

    @Test
    @WithUserDetails("qt01@nhathuoc.vn")
    void quanTriCanRenderAll20PermittedScreensAndInvoicePrint() throws Exception {
        String[] screens = {
                "/",
                "/donthuoc",
                "/khachhang",
                "/thuoc/tra-cuu-ma-vach",
                "/banhang/lich-su",
                "/kho/nhap-kho",
                "/kho/ton-kho",
                "/kho/phieu-kho",
                "/kho/in-tem",
                "/kho/duyet-phieu",
                "/canhbao",
                "/kho/dinh-muc",
                "/thongke/de-xuat-nhap",
                "/thongke/dashboard-nha-thuoc",
                "/thongke/dashboard-chuoi",
                "/thuoc/quan-ly",
                "/quantri/danh-muc-chuoi",
                "/quantri/nguoi-dung",
                "/quantri/cau-hinh",
                "/quantri/nhat-ky-doi-soat"
        };

        for (String url : screens) {
            MvcResult res = mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andReturn();
            String html = res.getResponse().getContentAsString();
            assertThat(html).as("Screen HTML for " + url).isNotBlank();
            assertThat(html).as("No server error page on " + url).doesNotContain("Whitelabel Error Page");
        }

        MvcResult lichSuRes = mockMvc.perform(get("/api/banhang/lich-su"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = objectMapper.readTree(lichSuRes.getResponse().getContentAsString()).get("duLieu");
        assertThat(arr.isArray()).isTrue();
        if (!arr.isEmpty()) {
            int gdId = arr.get(0).get("id").asInt();
            mockMvc.perform(get("/banhang/hoa-don/" + gdId))
                    .andExpect(status().isOk());
        }
    }

    @Test
    @WithUserDetails("ql01@nhathuoc.vn")
    void quanLyCanRenderPosCancelApproveAndDashboards() throws Exception {
        String[] screens = {
                "/",
                "/banhang/pos",
                "/banhang/lich-su",
                "/banhang/huy-giao-dich",
                "/donthuoc",
                "/khachhang",
                "/kho/nhap-kho",
                "/kho/ton-kho",
                "/kho/phieu-kho",
                "/kho/in-tem",
                "/kho/duyet-phieu",
                "/kho/dinh-muc",
                "/canhbao",
                "/thongke/de-xuat-nhap",
                "/thongke/dashboard-nha-thuoc",
                "/thongke/dashboard-chuoi"
        };
        for (String url : screens) {
            mockMvc.perform(get(url)).andExpect(status().isOk());
        }
    }

    @Test
    @WithUserDetails("ds01@nhathuoc.vn")
    void duocSiScreensAndRbacRestrictionsWork() throws Exception {
        String[] allowed = {
                "/",
                "/banhang/pos",
                "/banhang/lich-su",
                "/donthuoc",
                "/khachhang",
                "/thuoc/tra-cuu-ma-vach",
                "/kho/ton-kho",
                "/canhbao",
                "/thongke/dashboard-nha-thuoc"
        };
        for (String url : allowed) {
            mockMvc.perform(get(url)).andExpect(status().isOk());
        }

        String[] forbidden = {
                "/banhang/huy-giao-dich",
                "/kho/nhap-kho",
                "/kho/duyet-phieu",
                "/kho/dinh-muc",
                "/thongke/de-xuat-nhap",
                "/thongke/dashboard-chuoi",
                "/thuoc/quan-ly",
                "/quantri/nguoi-dung",
                "/quantri/cau-hinh",
                "/quantri/nhat-ky-doi-soat"
        };
        for (String url : forbidden) {
            mockMvc.perform(get(url)).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithUserDetails("tk01@nhathuoc.vn")
    void thuKhoScreensAndRbacRestrictionsWork() throws Exception {
        String[] allowed = {
                "/",
                "/kho/nhap-kho",
                "/kho/ton-kho",
                "/kho/phieu-kho",
                "/kho/in-tem",
                "/canhbao",
                "/thongke/de-xuat-nhap",
                "/thongke/dashboard-nha-thuoc"
        };
        for (String url : allowed) {
            mockMvc.perform(get(url)).andExpect(status().isOk());
        }

        String[] forbidden = {
                "/banhang/pos",
                "/banhang/huy-giao-dich",
                "/kho/duyet-phieu",
                "/kho/dinh-muc",
                "/thongke/dashboard-chuoi",
                "/quantri/nguoi-dung"
        };
        for (String url : forbidden) {
            mockMvc.perform(get(url)).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithUserDetails("qt01@nhathuoc.vn")
    void quanTriBlockedFromPosAndBranchCancelAndAllApisAndExcelExportsWork() throws Exception {
        mockMvc.perform(get("/banhang/pos")).andExpect(status().isForbidden());
        mockMvc.perform(get("/banhang/huy-giao-dich")).andExpect(status().isForbidden());

        mockMvc.perform(get("/api/barcode/validate-ean13").param("code", "8935001200012"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/barcode/parse-gs1").param("raw", "(01)08935001200012(17)281231(10)LO2026A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true))
                .andExpect(jsonPath("$.duLieu.soLo").value("LO2026A"));

        String[] getApis = {
                "/api/thuoc/tim-kiem?q=a",
                "/api/thuoc/nhom",
                "/api/kho/ton-thuoc",
                "/api/kho/ton-lo",
                "/api/canhbao/tong-hop",
                "/api/canhbao/han-dung",
                "/api/canhbao/ton-thap",
                "/api/canhbao/ton-cham",
                "/api/thongke/nhu-cau-khu-vuc",
                "/api/thongke/xu-huong-thang",
                "/api/thongke/top-thuoc",
                "/api/thongke/hieu-suat",
                "/api/cauhinh/audit-log",
                "/api/khuvuc",
                "/api/nhathuoc",
                "/api/nhacungcap",
                "/api/nguoidung"
        };
        for (String api : getApis) {
            mockMvc.perform(get(api)).andExpect(status().isOk());
        }

        MvcResult doiSoat = mockMvc.perform(get("/api/kho/doi-soat"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode dsNode = objectMapper.readTree(doiSoat.getResponse().getContentAsString());
        assertThat(dsNode.get("duLieu").size()).as("sp_DoiSoatTonKho discrepancies").isEqualTo(0);

        String[] excelUrls = {
                "/api/thongke/excel/nhu-cau-khu-vuc",
                "/api/thongke/excel/hieu-suat",
                "/api/thongke/excel/top-thuoc",
                "/api/thongke/excel/de-xuat-nhap"
        };
        for (String excelUrl : excelUrls) {
            MvcResult xlsRes = mockMvc.perform(get(excelUrl))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
                    .andReturn();
            byte[] bytes = xlsRes.getResponse().getContentAsByteArray();
            assertThat(bytes.length).as("XLSX size for " + excelUrl).isGreaterThan(2000);
            try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
                assertThat(wb.getNumberOfSheets()).isGreaterThanOrEqualTo(1);
                XSSFSheet sheet = wb.getSheetAt(0);
                assertThat(sheet.getLastRowNum()).as("Rows in " + excelUrl).isGreaterThan(5);
            }
        }
    }

    @Test
    @WithUserDetails("ql01@nhathuoc.vn")
    void rxPrescriptionBlockingRuleWorks() throws Exception {
        // Find an Rx medicine (canKeDon == true) from medicine search API
        MvcResult searchRes = mockMvc.perform(get("/api/thuoc/tim-kiem").param("q", "Zinnat"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode duLieu = objectMapper.readTree(searchRes.getResponse().getContentAsString()).get("duLieu");
        Integer rxThuocId = null;
        for (JsonNode row : duLieu) {
            if (row.has("canKeDon") && row.get("canKeDon").asBoolean()) {
                rxThuocId = row.get("id").asInt();
                break;
            }
        }
        assertThat(rxThuocId).as("Rx medicine Zinnat found").isNotNull();

        // Attempting to checkout Rx medicine without attaching donThuocId must be rejected with 50004 (BR01)
        String rxCartJson = "{\"nhaThuocId\":1,\"phuongThucThanhToan\":\"TIEN_MAT\",\"chiTiet\":[{\"thuoc_id\":" + rxThuocId + ",\"so_luong\":1}]}";
        mockMvc.perform(post("/api/banhang/thanh-toan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rxCartJson))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.thanhCong").value(false))
                .andExpect(jsonPath("$.maLoi").value("50004"));
    }

    @Test
    @Transactional
    @WithUserDetails("ql01@nhathuoc.vn")
    void posOtcCheckoutInvoicePrintAnd24hCancelRollbackCleanly() throws Exception {
        // Find an OTC medicine (canKeDon == false) from search API that has stock at NT001
        MvcResult searchRes = mockMvc.perform(get("/api/thuoc/tim-kiem").param("q", "Paracetamol"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode searchArr = objectMapper.readTree(searchRes.getResponse().getContentAsString()).get("duLieu");
        Integer otcThuocId = null;
        for (JsonNode row : searchArr) {
            if (row.has("canKeDon") && !row.get("canKeDon").asBoolean()) {
                otcThuocId = row.get("id").asInt();
                break;
            }
        }
        assertThat(otcThuocId).as("OTC medicine Paracetamol found").isNotNull();

        // 1. Preview FEFO
        String previewJson = "{\"nhaThuocId\":1,\"chiTiet\":[{\"thuoc_id\":" + otcThuocId + ",\"so_luong\":1}]}";
        mockMvc.perform(post("/api/banhang/xem-truoc-fefo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(previewJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true));

        // 2. Checkout OTC
        String cartJson = "{\"nhaThuocId\":1,\"phuongThucThanhToan\":\"TIEN_MAT\",\"chiTiet\":[{\"thuoc_id\":" + otcThuocId + ",\"so_luong\":1}]}";
        MvcResult payRes = mockMvc.perform(post("/api/banhang/thanh-toan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cartJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true))
                .andReturn();

        int newGdId = objectMapper.readTree(payRes.getResponse().getContentAsString())
                .get("duLieu").get("id").asInt();

        // 3. Render printable receipt page
        mockMvc.perform(get("/banhang/hoa-don/" + newGdId))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("HÓA ĐƠN")));

        // 4. Cancel sale within 24h (restores stock)
        mockMvc.perform(post("/api/banhang/huy/" + newGdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lyDo\":\"Kiểm thử tự động hoàn tác\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true));
    }

    @Test
    @Transactional
    @WithUserDetails("ql01@nhathuoc.vn")
    void twoStepWarehouseReceiptAndInterBranchTransferRollbackCleanly() throws Exception {
        // 1. Create 2-step warehouse receipt (CHO_DUYET)
        String nsx = LocalDate.now().minusMonths(1).toString();
        String hsd = LocalDate.now().plusYears(2).toString();
        String nhapJson = "{\"nhaThuocId\":1,\"nhaCungCapId\":1,\"ghiChu\":\"Test auto\",\"chiTiet\":[{" +
                "\"thuoc_id\":1,\"so_lo\":\"LO-AUTOTEST-999\",\"ngay_san_xuat\":\"" + nsx + "\"," +
                "\"han_dung\":\"" + hsd + "\",\"so_luong\":10,\"gia_nhap\":1500}]}";

        MvcResult nhapRes = mockMvc.perform(post("/api/kho/nhap-kho")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nhapJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true))
                .andExpect(jsonPath("$.duLieu.trangThai").value("CHO_DUYET"))
                .andReturn();

        int phieuNhapId = objectMapper.readTree(nhapRes.getResponse().getContentAsString())
                .get("duLieu").get("id").asInt();

        // 2. Approve warehouse receipt -> HOAN_THANH
        mockMvc.perform(post("/api/kho/phieu/" + phieuNhapId + "/duyet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ketQua\":\"DUYET\",\"lyDo\":\"OK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true));

        // 3. Pick an available lot at NT001 and create + approve inter-branch transfer NT001 -> NT002
        MvcResult loRes = mockMvc.perform(get("/api/kho/ton-lo"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode loArr = objectMapper.readTree(loRes.getResponse().getContentAsString()).get("duLieu");
        Integer loThuocId = null;
        for (JsonNode lo : loArr) {
            int sl = lo.has("soLuongKhaDung") ? lo.get("soLuongKhaDung").asInt()
                    : (lo.has("soLuong") ? lo.get("soLuong").asInt() : 0);
            if (sl >= 2 && lo.has("loThuocId")) {
                loThuocId = lo.get("loThuocId").asInt();
                break;
            }
        }
        assertThat(loThuocId).as("Available lot at NT001 for transfer").isNotNull();

        String dcJson = "{\"nhaThuocNguonId\":1,\"nhaThuocDichId\":2,\"ghiChu\":\"Test transfer\"," +
                "\"chiTiet\":[{\"lo_thuoc_id\":" + loThuocId + ",\"so_luong\":1}]}";
        MvcResult dcRes = mockMvc.perform(post("/api/kho/dieu-chuyen")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dcJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true))
                .andExpect(jsonPath("$.duLieu.trangThai").value("CHO_DUYET"))
                .andReturn();

        int phieuDcId = objectMapper.readTree(dcRes.getResponse().getContentAsString())
                .get("duLieu").get("id").asInt();

        mockMvc.perform(post("/api/kho/phieu/" + phieuDcId + "/duyet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ketQua\":\"DUYET\",\"lyDo\":\"OK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true));

        // 4. Create + reject disposal slip (XUAT_HUY) -> TU_CHOI (stock unchanged)
        String xhJson = "{\"nhaThuocId\":1,\"lyDo\":\"HU_HONG\",\"ghiChu\":\"Test disposal\"," +
                "\"chiTiet\":[{\"lo_thuoc_id\":" + loThuocId + ",\"so_luong\":1}]}";
        MvcResult xhRes = mockMvc.perform(post("/api/kho/xuat-huy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(xhJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true))
                .andExpect(jsonPath("$.duLieu.trangThai").value("CHO_DUYET"))
                .andReturn();

        int phieuXhId = objectMapper.readTree(xhRes.getResponse().getContentAsString())
                .get("duLieu").get("id").asInt();

        mockMvc.perform(post("/api/kho/phieu/" + phieuXhId + "/duyet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ketQua\":\"TU_CHOI\",\"lyDo\":\"Bao bì còn nguyên\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thanhCong").value(true));
    }
}
