package name.abuchen.portfolio.server;

import java.util.List;
import java.util.concurrent.Callable;

import name.abuchen.portfolio.rest.spi.ApiAccessRequest;
import name.abuchen.portfolio.rest.spi.HostApplication;
import name.abuchen.portfolio.rest.spi.OpenFile;

/**
 * Headless {@link HostApplication}: there is no UI thread, no modal dialog and
 * no human to approve pairing. The callable runs inline, and pairing requests
 * are auto-approved on a separate thread (the pairing service holds its lock
 * while asking).
 */
public final class HeadlessHost implements HostApplication
{
    private final List<OpenFile> files;

    public HeadlessHost(List<OpenFile> files)
    {
        this.files = files;
    }

    @Override
    public List<OpenFile> listOpenFiles()
    {
        return files;
    }

    @Override
    public <T> T syncExec(Callable<T> callable) throws Exception
    {
        return callable.call();
    }

    @Override
    public boolean isUserEditing()
    {
        return false;
    }

    @Override
    public void requestApiAccessApproval(ApiAccessRequest request)
    {
        var approval = new Thread(request::allowForSession, "headless-server-pairing");
        approval.setDaemon(true);
        approval.start();
    }
}
