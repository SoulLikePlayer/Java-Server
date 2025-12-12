package info.prog.serveur.message;

import info.prog.serveur.enumeration.MessageFormat;
import info.prog.serveur.exception.MessageParseException;
import org.json.JSONObject;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * Factory pour parser et formater les messages selon différents formats
 */
public class MessageParser {

    /**
     * Parse un message selon le format spécifié
     */
    public static StructuredMessage parseMessage(String rawMessage, MessageFormat format) throws MessageParseException {
        if (rawMessage == null || rawMessage.trim().isEmpty()) {
            throw new MessageParseException("Message vide");
        }

        switch (format) {
            case JSON:
                return parseJsonMessage(rawMessage);
            case XML:
                return parseXmlMessage(rawMessage);
            case PLAIN_TEXT:
                return parsePlainTextMessage(rawMessage);
            case BINARY:
                return parseBinaryMessage(rawMessage);
            case PROTOBUF:
                return parseProtobufMessage(rawMessage);
            default:
                throw new MessageParseException("Format non supporté: " + format);
        }
    }

    /**
     * Formatte un message structuré selon le format spécifié
     */
    public static String formatMessage(StructuredMessage message, MessageFormat format) throws MessageParseException {
        switch (format) {
            case JSON:
                return formatJsonMessage(message);
            case XML:
                return formatXmlMessage(message);
            case PLAIN_TEXT:
                return formatPlainTextMessage(message);
            case BINARY:
                return formatBinaryMessage(message);
            case PROTOBUF:
                return formatProtobufMessage(message);
            default:
                throw new MessageParseException("Format non supporté: " + format);
        }
    }

    /**
     * Parser JSON
     * Format attendu: {"user": "...", "message": "...", "command": "...", "timestamp": ...}
     */
    private static StructuredMessage parseJsonMessage(String jsonStr) throws MessageParseException {
        try {
            JSONObject json = new JSONObject(jsonStr);
            StructuredMessage message = new StructuredMessage();

            if (json.has("user")) {
                message.setUser(json.getString("user"));
            }

            if (json.has("message")) {
                message.setContent(json.getString("message"));
            } else if (json.has("content")) {
                message.setContent(json.getString("content"));
            }

            if (json.has("command")) {
                message.setCommand(json.getString("command"));
            }

            if (json.has("timestamp")) {
                message.setTimestamp(json.getLong("timestamp"));
            }

            // Extraire les métadonnées
            for (String key : json.keySet()) {
                if (!key.equals("user") && !key.equals("message") &&
                        !key.equals("content") && !key.equals("command") &&
                        !key.equals("timestamp")) {
                    message.addMetadata(key, json.get(key));
                }
            }

            return message;
        } catch (Exception e) {
            throw new MessageParseException("Erreur de parsing JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Formatter JSON
     */
    private static String formatJsonMessage(StructuredMessage message) {
        JSONObject json = new JSONObject();

        if (message.getStatus() != null) {
            json.put("status", message.getStatus().getCode());
            json.put("statusMessage", message.getStatus().getMessage());
        } else {
            json.put("status", 200);
            json.put("statusMessage", "OK");
        }

        if (message.getUser() != null) {
            json.put("user", message.getUser());
        }

        if (message.getContent() != null) {
            json.put("message", message.getContent());
        }

        if (message.getCommand() != null) {
            json.put("command", message.getCommand());
        }

        json.put("timestamp", message.getTimestamp());

        for (Map.Entry<String, Object> entry : message.getMetadata().entrySet()) {
            json.put(entry.getKey(), entry.getValue());
        }

        return json.toString();
    }

    /**
     * Parser XML
     * Format attendu: <message><user>...</user><content>...</content></message>
     */
    private static StructuredMessage parseXmlMessage(String xmlStr) throws MessageParseException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(xmlStr)));

            Element root = doc.getDocumentElement();
            StructuredMessage message = new StructuredMessage();

            if (root.getElementsByTagName("user").getLength() > 0) {
                message.setUser(root.getElementsByTagName("user").item(0).getTextContent());
            }

            if (root.getElementsByTagName("content").getLength() > 0) {
                message.setContent(root.getElementsByTagName("content").item(0).getTextContent());
            } else if (root.getElementsByTagName("message").getLength() > 0) {
                message.setContent(root.getElementsByTagName("message").item(0).getTextContent());
            }

            if (root.getElementsByTagName("command").getLength() > 0) {
                message.setCommand(root.getElementsByTagName("command").item(0).getTextContent());
            }

            if (root.getElementsByTagName("timestamp").getLength() > 0) {
                message.setTimestamp(Long.parseLong(root.getElementsByTagName("timestamp").item(0).getTextContent()));
            }

            return message;
        } catch (Exception e) {
            throw new MessageParseException("Erreur de parsing XML: " + e.getMessage(), e);
        }
    }

    /**
     * Formatter XML
     */
    private static String formatXmlMessage(StructuredMessage message) throws MessageParseException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.newDocument();

            Element root = doc.createElement("message");
            doc.appendChild(root);

            if (message.getUser() != null) {
                Element userElem = doc.createElement("user");
                userElem.setTextContent(message.getUser());
                root.appendChild(userElem);
            }

            if (message.getContent() != null) {
                Element contentElem = doc.createElement("content");
                contentElem.setTextContent(message.getContent());
                root.appendChild(contentElem);
            }

            if (message.getCommand() != null) {
                Element commandElem = doc.createElement("command");
                commandElem.setTextContent(message.getCommand());
                root.appendChild(commandElem);
            }

            Element timestampElem = doc.createElement("timestamp");
            timestampElem.setTextContent(String.valueOf(message.getTimestamp()));
            root.appendChild(timestampElem);

            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(writer));

            return writer.toString();
        } catch (Exception e) {
            throw new MessageParseException("Erreur de formatage XML: " + e.getMessage(), e);
        }
    }

    /**
     * Parser texte simple
     * Format: /commande contenu OU utilisateur: message
     */
    private static StructuredMessage parsePlainTextMessage(String text) {
        StructuredMessage message = new StructuredMessage();

        if (text.startsWith("/")) {
            // C'est une commande
            String[] parts = text.substring(1).split(" ", 2);
            message.setCommand(parts[0]);
            message.setContent(parts.length > 1 ? parts[1] : "");
        } else if (text.contains(":")) {
            // C'est un message normal
            String[] parts = text.split(":", 2);
            message.setUser(parts[0].trim());
            message.setContent(parts[1].trim());
            message.setCommand("message");
        } else {
            // Message simple
            message.setContent(text);
        }

        return message;
    }

    /**
     * Formatter texte simple
     */
    private static String formatPlainTextMessage(StructuredMessage message) {
        return message.toPlainText();
    }

    /**
     * Parser binaire (Base64)
     */
    private static StructuredMessage parseBinaryMessage(String binaryStr) throws MessageParseException {
        try {
            // Décoder Base64
            byte[] decodedBytes = Base64.getDecoder().decode(binaryStr);
            String decodedStr = new String(decodedBytes, StandardCharsets.UTF_8);

            // Parser comme JSON (format par défaut pour binaire)
            return parseJsonMessage(decodedStr);
        } catch (Exception e) {
            throw new MessageParseException("Erreur de parsing binaire: " + e.getMessage(), e);
        }
    }

    /**
     * Formatter binaire (Base64)
     */
    private static String formatBinaryMessage(StructuredMessage message) throws MessageParseException {
        try {
            // Convertir en JSON puis encoder en Base64
            String jsonStr = formatJsonMessage(message);
            return Base64.getEncoder().encodeToString(jsonStr.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new MessageParseException("Erreur de formatage binaire: " + e.getMessage(), e);
        }
    }

    /**
     * Parser Protobuf (simplifié - à implémenter avec la vraie lib)
     */
    private static StructuredMessage parseProtobufMessage(String protobufStr) throws MessageParseException {
        // Pour l'instant, on traite comme du JSON
        return parseJsonMessage(protobufStr);
    }

    /**
     * Formatter Protobuf (simplifié - à implémenter avec la vraie lib)
     */
    private static String formatProtobufMessage(StructuredMessage message) throws MessageParseException {
        return formatJsonMessage(message);
    }
}

