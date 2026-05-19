package ru.loolzaaa.siemens.logopresetter.net;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import ru.loolzaaa.siemens.logopresetter.LogoPresetter;

public class DataTransferManager {
    public static DataTransfer confirmUnknownType(String ip, int port, String customHost) {
        DataTransfer returnDt = null;
        ConnectBM socketLogo8Thread = new ConnectBM(ip, port, customHost, DataTransfer.SOCKETLOGO8_INTERFACE);
        ConnectBM httpThread = new ConnectBM(ip, port, customHost, DataTransfer.HTTP_INTERFACE);
        socketLogo8Thread.start();
        httpThread.start();
        while (true) {
            if (socketLogo8Thread.isConnected()) {
                System.out.println("Tcp Data Transfer connected");
                returnDt = socketLogo8Thread.getDt();
            }
            if (httpThread.isConnected() && socketLogo8Thread.isThreadFinished() && !socketLogo8Thread.isConnected()) {
                System.out.println("Http Data Transfer connected");
                returnDt = httpThread.getDt();
            }
            if (returnDt != null) {
                break;
            }
            boolean isSocketLogo8ThreadFailed = socketLogo8Thread.isThreadFinished() && !socketLogo8Thread.isConnected();
            boolean isHttpThreadFailed = httpThread.isThreadFinished() && !httpThread.isConnected();
            if (isSocketLogo8ThreadFailed && isHttpThreadFailed) {
                throw new RuntimeException("Connection failed for all data transfer types");
            }
            try {
                Thread.sleep(100L);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        if (returnDt instanceof HttpDataTransfer) {
            returnDt.getDeviceType();
        }
        return returnDt;
    }

    @RequiredArgsConstructor
    public static class ConnectBM extends Thread {

        private final String ip;
        private final int portNr;
        private final String customHost;
        private final String connectType;

        @Getter
        private boolean threadFinished = false;
        @Getter
        private boolean connected = false;

        @Getter
        private DataTransfer dt = null;

        @Override
        public void run() {
            try {
                if (this.connectType.equals(DataTransfer.SOCKETLOGO8_INTERFACE)) {
                    this.dt = TcpDataTransfer.openConnection(this.ip, this.portNr, customHost);
                    if (LogoPresetter.Config.debug) {
                        System.out.println("[DEBUG] Tcp Data Transfer connection opened");
                    }
                } else if (this.connectType.equals(DataTransfer.HTTP_INTERFACE)) {
                    this.dt = HttpDataTransfer.openConnection(this.ip, this.portNr);
                    if (LogoPresetter.Config.debug) {
                        System.out.println("[DEBUG] Http Data Transfer connection opened");
                    }
                }
                if (this.dt != null) {
                    this.connected = true;
                }
                this.threadFinished = true;
            } catch (Exception e) {
                System.err.printf("Error for %s connect type: %s%n", connectType, e.getMessage());
                if (this.dt != null) {
                    this.connected = true;
                }
                this.threadFinished = true;
            }
        }
    }
}
