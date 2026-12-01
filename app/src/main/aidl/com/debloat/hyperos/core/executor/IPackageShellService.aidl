package com.debloat.hyperos.core.executor;

interface IPackageShellService {
    String executeCommand(String command);
    String[] executeBatchCommands(in String[] commands);
    void destroy();
}
