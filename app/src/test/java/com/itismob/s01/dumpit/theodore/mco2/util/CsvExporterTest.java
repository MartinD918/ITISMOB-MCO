package com.itismob.s01.dumpit.theodore.mco2.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.itismob.s01.dumpit.theodore.mco2.model.PatientCase;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CsvExporterTest {

    private static PatientCase c(String number, String procedure, String role, String complexity) {
        PatientCase p = new PatientCase();
        p.setCaseNumber(number);
        p.setProcedure(procedure);
        p.setResidentRole(role);
        p.setComplexity(complexity);
        p.setStatus(PatientCase.STATUS_APPROVED);
        p.setProcedureDate("2026-10-02");
        p.setPatientName("Maria Santos");
        p.setResidentId(1);
        return p;
    }

    @Test
    public void escapeQuotesOnlyWhenNeeded() {
        assertEquals("plain", CsvExporter.escape("plain"));
        assertEquals("\"a, b\"", CsvExporter.escape("a, b"));
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escape("say \"hi\""));
        assertEquals("\"two\nlines\"", CsvExporter.escape("two\nlines"));
        assertEquals("", CsvExporter.escape(null));
    }

    @Test
    public void summaryHasHeaderSectionsAndOneRowPerProcedure() {
        List<PatientCase> cases = Arrays.asList(
                c("1", "Primary Cesarean Section", "Primary Surgeon", "ROUTINE"),
                c("2", "Myomectomy, Abdominal", "First Assist", "COMPLEX"));
        String csv = CsvExporter.build(CaseSummary.of(cases), "Dr. Elara De Guzman", "Oct 1, 2026 – Oct 17, 2026",
                "All statuses", null, null);
        String[] lines = csv.split("\n");

        assertEquals("MedVault Case Summary", lines[0]);
        assertTrue(csv.contains("For,Dr. Elara De Guzman"));
        assertTrue(csv.contains("Procedure,Total,Primary Surgeon,First Assist,Second Assist,Observer,Routine,Complex,Not yet tagged"));
        assertTrue(csv.contains("Primary Cesarean Section,1,1,0,0,0,1,0,0"));
        assertTrue(csv.contains("\"Myomectomy, Abdominal\",1,0,1,0,0,0,1,0"));
        assertTrue(csv.contains("All procedures,2,1,1,0,0,1,1,0"));
    }

    @Test
    public void caseListIsOptionalAndNeverContainsPatientNames() {
        List<PatientCase> cases = Collections.singletonList(c("2026-00001", "Myomectomy", "Primary Surgeon", "ROUTINE"));
        java.util.Map<Long, String> names = Collections.singletonMap(1L, "Dr. Elara De Guzman");

        String withList = CsvExporter.build(CaseSummary.of(cases), "x", "y", "z", cases, names);
        assertTrue(withList.contains("Case Number,Procedure Date,Procedure,Resident,Role,Complexity,Status"));
        assertTrue(withList.contains("2026-00001,2026-10-02,Myomectomy,Dr. Elara De Guzman,Primary Surgeon,Routine,Approved"));
        assertFalse(withList.contains("Maria Santos"));

        String without = CsvExporter.build(CaseSummary.of(cases), "x", "y", "z", null, null);
        assertFalse(without.contains("Case Number"));
    }
}
