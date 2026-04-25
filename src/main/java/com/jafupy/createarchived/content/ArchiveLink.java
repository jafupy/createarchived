package com.jafupy.createarchived.content;

import java.util.UUID;

public interface ArchiveLink {
    UUID archiveNetworkId();

    void setArchiveNetworkId(UUID networkId);
}
