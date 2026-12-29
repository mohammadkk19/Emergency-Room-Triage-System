public class Patient {
   final String id;
   final String name;
   int severity;
   final long sequence;

   Patient(String var1, String var2, int var3, long var4) {
      this.id = var1;
      this.name = var2;
      this.severity = var3;
      this.sequence = var4;
   }

   boolean isBefore(Patient var1) {
      if (this.severity != var1.severity) {
         return this.severity < var1.severity;
      } else {
         return this.sequence < var1.sequence;
      }
   }
}