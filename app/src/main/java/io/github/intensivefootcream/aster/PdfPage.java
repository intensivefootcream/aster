package io.github.intensivefootcream.aster;

import android.app.Service;
import android.content.Intent;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.os.*;
import java.io.ByteArrayOutputStream;

public final class PdfPage extends Service {
    @Override public IBinder onBind(Intent intent){
        return new Messenger(new Handler(getMainLooper(),m->{
            ParcelFileDescriptor fd=m.getData().getParcelable("file");
            Messenger out=m.replyTo;
            new Thread(()->{
                Message response=Message.obtain();
                try(ParcelFileDescriptor input=fd;PdfRenderer pdf=new PdfRenderer(input);PdfRenderer.Page page=pdf.openPage(0)){
                    double scale=864d/Math.max(page.getWidth(),page.getHeight());
                    Bitmap b=Bitmap.createBitmap(Math.max(1,(int)(page.getWidth()*scale)),Math.max(1,(int)(page.getHeight()*scale)),Bitmap.Config.ARGB_8888);
                    b.eraseColor(Color.WHITE);
                    page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    ByteArrayOutputStream buf=new ByteArrayOutputStream();
                    b.compress(Bitmap.CompressFormat.JPEG,82,buf);
                    if(buf.size()<500000)response.getData().putByteArray("page",buf.toByteArray());
                }catch(Exception ignored){}
                try{out.send(response);}catch(Exception ignored){}
            },"Preview page").start();
            return true;
        })).getBinder();
    }
}
