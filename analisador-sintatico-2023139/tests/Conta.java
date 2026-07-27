public class Conta {
    private String titular;
    private double saldo;

    public Conta(String titular, double saldoInicial) {
        this.titular = titular;
        this.saldo = saldoInicial;
    }

    public void depositar(double valor) {
        if (valor > 0) {
            saldo += valor;
        }
    }

    public boolean levantar(double valor) {
        if (valor > 0 && saldo >= valor) {
            saldo -= valor;
            return true;
        }
        return false;
    }

    public double getSaldo() {
        return saldo;
    }

    public static void main(String[] args) {
        Conta c = new Conta("Maria", 1000.0);
        c.depositar(500.0);
        c.levantar(200.0);
        System.out.println("Saldo: " + c.getSaldo());
    }
}
