package com.lanshare.network;

import java.io.*;
import java.net.Socket;

public class FileClient {

    public static boolean sendFile(String host, int port, File file) {
        String fileName;
        long fileSize;
        if (file == null || !file.isFile()) {
            System.out.println("File does not exist or is not a regular file");
            return false;
        } else {
            fileName = file.getName();
            fileSize = file.length();
        }
        try(Socket clientSocket = new Socket(host, port);
            DataOutputStream dataOutputStream = new DataOutputStream(clientSocket.getOutputStream());
            FileInputStream fileInputStream = new FileInputStream(file);
            DataInputStream dataInputStream = new DataInputStream(clientSocket.getInputStream())) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            dataOutputStream.writeUTF(fileName);
            dataOutputStream.writeLong(fileSize);
            dataOutputStream.flush();

            boolean accepted = dataInputStream.readBoolean();
            if(!accepted) {
                System.out.println("Receiver rejected the file.");
                return false;
            }

            while ((bytesRead = fileInputStream.read(buffer)) != -1){
                dataOutputStream.write(buffer, 0, bytesRead);
            }
            dataOutputStream.flush();
            boolean acceptedFile = dataInputStream.readBoolean();
            return acceptedFile;
        } catch (IOException e) {
            System.out.println(e.getMessage());
            return false;
        }
    }
}
