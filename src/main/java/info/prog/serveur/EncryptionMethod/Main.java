package info.prog.serveur.EncryptionMethod;

public class Main {
    public static void main(String[] args) {
        EncryptionBinary test = new EncryptionBinary();

        String e = test.Encryption("Bonjour, vive le binaire !");
        System.out.println(e);

        String d = test.Decryption(e);
        System.out.println(d);
    }
}