import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TriageQueueTest {

    @Test
    void servesBySeverityThenArrival() {
        TriageQueue q = new TriageQueue();
        q.admit("A", "Ali", 3);
        q.admit("B", "Bilal", 1);
        q.admit("C", "Sara", 3);
        assertEquals("B", q.serveNext().id);
        assertEquals("A", q.serveNext().id);
        assertEquals("C", q.serveNext().id);
    }

    @Test
    void retriageAndRemoveKeepHeapValid() {
        TriageQueue q = new TriageQueue();
        for (int i = 1; i <= 10; i++) q.admit("P" + i, "Patient " + i, i % 5 + 1);
        q.updateSeverity("P4", 1);
        assertTrue(q.isValid());
        q.updateSeverity("P5", 5);
        assertTrue(q.isValid());
        q.remove("P6");
        assertTrue(q.isValid());
        assertEquals(9, q.size());
    }

    @Test
    void rejectsBadInput() {
        TriageQueue q = new TriageQueue();
        assertThrows(IllegalArgumentException.class, () -> q.serveNext());
        q.admit("A", "Ali", 3);
        assertThrows(IllegalArgumentException.class, () -> q.admit("A", "Sara", 2));
        assertThrows(IllegalArgumentException.class, () -> q.admit("B", "Bilal", 9));
        assertThrows(IllegalArgumentException.class, () -> q.find("Z"));
    }
}
