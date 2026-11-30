package academia.infra;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/** Formatação de datas para as mensagens mostradas ao usuário. */
public final class Formato {
    
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MM/yyyy");

    private Formato() {
    }

    public static String data(LocalDate data) {
        return data.format(DATA);
    }

    public static String mes(YearMonth mes) {
        return mes.format(MES);
    }
}
