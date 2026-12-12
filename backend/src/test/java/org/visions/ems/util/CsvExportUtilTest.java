package org.visions.ems.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvExportUtilTest {

    @Test
    void writeCsv_includesHeadersAndSanitizesFormulas() {
        byte[] bytes = CsvExportUtil.writeCsv(
                List.of("Student Code", "Name", "Notes"),
                List.of(
                        List.of("VGE-2026-0001", "Divya", "=CMD()"),
                        List.of("VGE-2026-0002", "Karthik", "+123")
                )
        );
        String text = new String(bytes, StandardCharsets.UTF_8);
        assertThat(text).contains("Student Code,Name,Notes");
        assertThat(text).contains("VGE-2026-0001,Divya,'=CMD()");
        assertThat(text).contains("VGE-2026-0002,Karthik,'+123");
    }
}
