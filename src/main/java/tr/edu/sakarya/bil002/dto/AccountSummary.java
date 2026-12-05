package tr.edu.sakarya.bil002.dto;

/**
 * Hesap özeti yanıtı (TDD ile eklenen özellik): GET /api/accounts/{accountNumber}/summary.
 *
 * @param accountNumber    hesap numarası
 * @param totalDeposited   başarılı (SUCCESS) DEPOSIT işlemlerinin toplamı
 * @param totalWithdrawn   başarılı (SUCCESS) WITHDRAWAL işlemlerinin toplamı
 * @param transactionCount işlem geçmişindeki tüm kayıtların sayısı
 */
public record AccountSummary(String accountNumber, double totalDeposited, double totalWithdrawn,
                             int transactionCount) {
}
