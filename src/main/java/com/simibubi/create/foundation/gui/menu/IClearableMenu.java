package com.simibubi.create.foundation.gui.menu;

import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public interface IClearableMenu {

	default void sendClearPacket() {
		ClientPacketDistributor.sendToServer(ClearMenuPacket.INSTANCE);
	}

	void clearContents();

}
