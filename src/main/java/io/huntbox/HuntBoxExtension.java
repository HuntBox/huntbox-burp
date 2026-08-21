package io.huntbox;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;

public class HuntBoxExtension implements BurpExtension {

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("HuntBox");

        HuntBoxClient client = new HuntBoxClient(api);

        HuntBoxTab tab = new HuntBoxTab(api, client);

        HuntBoxContextMenu contextMenu = new HuntBoxContextMenu(client);

        api.userInterface().registerSuiteTab("HuntBox", tab);

        api.userInterface().registerContextMenuItemsProvider(contextMenu);

        HuntBoxLogger.info(api, "HuntBox extension loaded successfully.");
    }

}