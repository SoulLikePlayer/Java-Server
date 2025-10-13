package info.prog.serveur.EncryptionMethod;

/**
 * Classe interface pour les différente méthode de cryptage présent sur le serveur
 */
public interface Encryption {
    String Encryption(String NoCryptedMessage);
    String Decryption(String EncryptedMessage);
}
