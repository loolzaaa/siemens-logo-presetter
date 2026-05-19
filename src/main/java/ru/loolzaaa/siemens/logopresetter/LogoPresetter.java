package ru.loolzaaa.siemens.logopresetter;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.impl.Arguments;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.ArgumentParserException;
import net.sourceforge.argparse4j.inf.Namespace;
import ru.loolzaaa.siemens.logopresetter.config.AccessControlSettings;
import ru.loolzaaa.siemens.logopresetter.config.LogoDataTransferWrapper;
import ru.loolzaaa.siemens.logopresetter.hardware.BaseHardware;
import ru.loolzaaa.siemens.logopresetter.hardware.Hardware;
import ru.loolzaaa.siemens.logopresetter.net.DataTransfer;
import ru.loolzaaa.siemens.logopresetter.net.DataTransferManager;
import ru.loolzaaa.siemens.logopresetter.net.HttpDataTransfer;
import ru.loolzaaa.siemens.logopresetter.scan.DeviceInfo;
import ru.loolzaaa.siemens.logopresetter.scan.DeviceScannerManager;
import ru.loolzaaa.siemens.logopresetter.server.PresetterHttpServer;
import ru.loolzaaa.siemens.logopresetter.util.IPV4Utils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LogoPresetter {
    public static void main(String[] args) {
        System.out.println("Starting Siemens Logo Presetter...");

        ArgumentParser parser = ArgumentParsers.newFor("siemens-logo-presetter")
                .locale(Locale.US)
                .build()
                .description("Settings base properties for Siemens Logo 8 and newer.")
                .defaultHelp(true);
        parser.addArgument("mode")
                .choices("scan", "show", "set", "server")
                .required(true)
                .help("""
                        Application operation mode.
                        scan - start scan process.
                        show - receive details about device.
                        set - apply new settings to device.
                        server - start presetter int server mode on 12000 port""");

        parser.addArgument("--ip")
                .help("current ip address for device");
        parser.addArgument("--set-ip")
                .metavar("IP")
                .help("new ip address for device");
        parser.addArgument("--set-mask")
                .metavar("MASK")
                .setDefault("255.255.255.0")
                .help("new subnet mask for device");
        parser.addArgument("--set-gateway")
                .metavar("GATEWAY")
                .help("new gateway address for device");

        parser.addArgument("--host")
                .metavar("HOST")
                .help("custom host address");

        parser.addArgument("--debug")
                .action(Arguments.storeTrue())
                .help("Enable debug mode");

        Namespace n = null;
        try {
            n = parser.parseArgs(args);
            System.out.println("Current mode: " + n.getString("mode"));

            Config.debug = n.getBoolean("debug");
            if (Config.debug) {
                System.out.println("[DEBUG] Debug mode enabled");
            }

            boolean unknownIpAddress = n.get("ip") == null;
            if ("show".equals(n.get("mode")) && unknownIpAddress) {
                throw new ArgumentParserException("You must specify --ip argument for 'show' mode", parser);
            }

            boolean incorrectSetParams = n.get("set_ip") == null || n.get("set_mask") == null || n.get("set_gateway") == null;
            if ("set".equals(n.get("mode")) && (unknownIpAddress || incorrectSetParams)) {
                throw new ArgumentParserException("You must specify --ip and all --set-XXX arguments for 'set' mode", parser);
            }
            if ("set".equals(n.get("mode")) && incorrectSetParams) {
                try {
                    if (IPV4Utils.getInstance().formatToInt(n.getString("set_ip")) == 0) {
                        throw new ArgumentParserException("New IP Address format error", parser);
                    }
                    if (IPV4Utils.getInstance().formatToInt(n.getString("set_mask")) == 0) {
                        throw new ArgumentParserException("New Mask Address format error", parser);
                    }
                    if (IPV4Utils.getInstance().formatToInt(n.getString("set_gateway")) == 0) {
                        throw new ArgumentParserException("New Gateway Address format error", parser);
                    }
                } catch (IllegalArgumentException e) {
                    throw new ArgumentParserException(e.getMessage(), parser);
                }
            }
        } catch (ArgumentParserException e) {
            parser.handleError(e);
            System.exit(1);
        }

        final String mode = n.getString("mode");
        LogoPresetter logoPresetter = new LogoPresetter();
        if ("show".equals(mode)) {
            logoPresetter.showDeviceDetails(n.getString("ip"), n.getString("host"));
        } else if ("set".equals(mode)) {
            BaseHardware.IPConfig ipConfig = new BaseHardware.IPConfig();
            ipConfig.ip = n.getString("set_ip");
            ipConfig.mask = n.getString("set_mask");
            ipConfig.gateway = n.getString("set_gateway");
            logoPresetter.setDeviceProperties(n.getString("ip"), ipConfig, n.getString("host"));
        } else if ("scan".equals(mode)) {
            logoPresetter.scanAllDevices(n.getString("host"));
        } else if ("server".equals(mode)) {
            logoPresetter.startServer();
        } else {
            throw new IllegalArgumentException("Incorrect mode: " + mode);
        }
    }

    public List<Object> showDeviceDetails(String ipAddress, String customHost) {
        List<Object> deviceDetails = new ArrayList<>(3);
        DataTransfer dataTransfer = null;
        try {
            dataTransfer = DataTransferManager.confirmUnknownType(ipAddress, -1, customHost);

            String fwVersion = dataTransfer.getFWVersion();
            String[] firmwareParts = fwVersion.split("\\.");
            fwVersion = firmwareParts[0] + "." + firmwareParts[1] + "." + firmwareParts[2];
            System.out.println("Firmware: " + fwVersion);
            deviceDetails.add(fwVersion);

            BaseHardware.IPConfig ipConfig = ((BaseHardware) dataTransfer.getHardware()).getIPConfig(dataTransfer);
            System.out.println("Ip address: " + ipConfig.ip);
            System.out.println("Mask: " + ipConfig.mask);
            System.out.println("Gateway: " + ipConfig.gateway);
            deviceDetails.add(ipConfig);

            if (!dataTransfer.isTransmissionPossible()) {
                throw new IllegalStateException("Transmission not possible");
            }
            LogoDataTransferWrapper logoDataTransferWrapper = new LogoDataTransferWrapper(dataTransfer);
            AccessControlSettings accessControlSettings = logoDataTransferWrapper.getAccessControlSettings();
            dataTransfer.startLogo();

            System.out.println("LSC/LWE access: " + (accessControlSettings.getLscUser().isEnabled() ? "enabled" : "disabled"));
            System.out.println("S7 access: " + (accessControlSettings.getS7Access().isEnabled() ? "enabled" : "disabled"));
            System.out.println("Modbus access: " + (accessControlSettings.getModbusAccess().isEnabled() ? "enabled" : "disabled"));
            System.out.println("Web access: " + (accessControlSettings.getWebAccess().isEnabled() ? "enabled" : "disabled"));
            deviceDetails.add(accessControlSettings);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (dataTransfer != null) {
                dataTransfer.closePort();
            }
        }
        return deviceDetails;
    }

    public void setDeviceProperties(String ipAddress, BaseHardware.IPConfig ipConfig, String customHost) {
        DataTransfer dataTransfer = null;
        try {
            dataTransfer = DataTransferManager.confirmUnknownType(ipAddress, -1, customHost);

            if (dataTransfer instanceof HttpDataTransfer) {
                if (!((HttpDataTransfer) dataTransfer).prepareDt()) {
                    throw new RuntimeException("Can't refresh data transfer!");
                }
            }

            if (!dataTransfer.isTransmissionPossible()) {
                throw new IllegalStateException("Transmission not possible");
            }

            Hardware hw = dataTransfer.getHardware();
            ((BaseHardware) hw).setIPConfig(dataTransfer, ipConfig, true);
            System.out.println("IP configured successfully");

//            if (!dataTransfer.isTransmissionPossible()) {
//                throw new IllegalStateException("Transmission not possible");
//            }
//            LogoDataTransferWrapper logoDataTransferWrapper = new LogoDataTransferWrapper(dataTransfer);
//            AccessControlSettings accessControlSettings = logoDataTransferWrapper.getAccessControlSettings();
//            accessControlSettings.getS7Access().setEnabled(true);
//            logoDataTransferWrapper.setAccessControlSettings(accessControlSettings);
//            System.out.println("Access settings configured successfully.");

            dataTransfer.startLogo();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (dataTransfer != null) {
                dataTransfer.closePort();
            }
        }
    }

    public List<DeviceInfo> scanAllDevices(String customHost) {
        List<DeviceInfo> scan = DeviceScannerManager.getInstance().scan(customHost);
        System.out.println(scan);
        return scan;
    }

    public void startServer() {
        PresetterHttpServer presetterHttpServer = new PresetterHttpServer(this);
        try {
            presetterHttpServer.start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static class Config {
        public static boolean debug = false;
    }
}
