package com.gathin.tvhome;
import static org.junit.Assert.*;
import java.io.IOException;
import org.junit.Test;
public class UploadSessionTest {
    @Test public void sessionRoutesRetainFileParameter() throws IOException {
        UploadSession session=new UploadSession();
        assertEquals("GET /thumb?file=a.jpg HTTP/1.1",session.route("GET "+session.path+"thumb?file=a.jpg HTTP/1.1"));
    }
    @Test(expected=IOException.class) public void reopeningInvalidatesOldPairing() throws IOException {
        UploadSession first=new UploadSession();
        new UploadSession().route("GET "+first.path+" HTTP/1.1");
    }
    @Test(expected=IOException.class) public void noAnonymousRequests() throws IOException {
        new UploadSession().route("GET / HTTP/1.1");
    }
}
