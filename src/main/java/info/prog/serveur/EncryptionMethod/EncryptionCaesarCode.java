package info.prog.serveur.EncryptionMethod;

/**
 * Classe sur la base d'encryptage par code de caesar
 */
public class EncryptionCaesarCode implements Encryption{
    private int gap;

    @Override
    public String Encryption(String NoCryptedMessage) {
        String cryptedMessage = "";
        int j = 0;
        char c= ' ';
        for(int i=0;i<NoCryptedMessage.length();++i) {
            c = NoCryptedMessage.charAt(i);
            j = (this.gap+(int) c);
            if(j > 122) {
                j-=26;
            }
            cryptedMessage+=(char)j;
        }
        return cryptedMessage;
    }

    @Override
    public String Decryption(String EncryptedMessage) {
        String decryptedMessage = "";
        int j = 0;
        char c= ' ';
        for(int i=0;i< EncryptedMessage.length();++i) {
            c = EncryptedMessage.charAt(i);
            j = ((int) c - this.gap);
            if(j < 97 ) {
                j+=26;
            }
            decryptedMessage+=(char)j;
        }
        return decryptedMessage;
    }

    public int getGap() {
        return gap;
    }

    public void setGap(int gap) {
        this.gap = gap;
    }
}
