package com.des.bottleneck.core.engine;

import com.des.bottleneck.core.node.ServerNode;

public class ServiceEndEvent extends Event {
    private final ServerNode serverNode;
    private final int channelId;

    public ServiceEndEvent(double timestamp, ServerNode serverNode, int channelId) {
        super(timestamp, 2);
        this.serverNode = serverNode;
        this.channelId = channelId;
    }

    @Override
    public void execute(SimulationEngine engine) {
        serverNode.onServiceEnd(channelId, engine);
    }

    public ServerNode getServerNode() {
        return serverNode;
    }

    public int getChannelId() {
        return channelId;
    }
}
