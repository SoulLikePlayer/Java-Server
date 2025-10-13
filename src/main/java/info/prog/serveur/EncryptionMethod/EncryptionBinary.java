package info.prog.serveur.EncryptionMethod;

public class EncryptionBinary implements Encryption {

    @Override
    public String Encryption(String NoCryptedMessage) {
        byte[] bytes = NoCryptedMessage.getBytes();
        StringBuilder binary = new StringBuilder();

        for (int j = 0; j < bytes.length; j++) {
            byte b = bytes[j];
            int val = b;

            for (int i = 0; i < 8; i++) {
                binary.append((val & 128) == 0 ? 0 : 1);
                val <<= 1;
            }

            if (j < bytes.length - 1) {
                binary.append(' ');
            }
        }
        return binary.toString();
    }

    @Override
    public String Decryption(String EncryptedMessage) {
        if (EncryptedMessage == null || EncryptedMessage.trim().isEmpty()) {
            return "";
        }

        String[] binaryBytes = EncryptedMessage.split(" ");
        StringBuilder text = new StringBuilder();

        for (String binaryByte : binaryBytes) {
            if (binaryByte.length() == 8) {
                try {
                    int charCode = Integer.parseInt(binaryByte, 2);
                    text.append((char) charCode);
                } catch (NumberFormatException e) {
                    System.err.println("Octet binaire invalide: " + binaryByte);
                }
            }
        }

        return text.toString();
    }
}