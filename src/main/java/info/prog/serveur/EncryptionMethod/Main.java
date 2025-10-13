package info.prog.serveur.EncryptionMethod;

public class Main {
    public static void main(String[] args) {
        EncryptionCaesarCode test = new EncryptionCaesarCode();
        test.setGap(2);

        String e = test.Encryption("Bonjour");
        System.out.println(e);

        String d = test.Decryption(e);
        System.out.println(d);
    }
}