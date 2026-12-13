package org.rabochaya.projects;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Supplies explicit X/Y printer density in the JPEG JFIF header. */
final class SnapshotJpeg {
    private SnapshotJpeg() {}

    static void copyWithDensity(InputStream input,OutputStream output,int dpi)throws IOException {
        if(dpi<1||dpi>65535)throw new IllegalArgumentException("Некорректное разрешение JPEG");
        DataInputStream jpeg=new DataInputStream(input);
        DataOutputStream result=new DataOutputStream(output);
        if(jpeg.readUnsignedShort()!=0xffd8)throw new IOException("Некорректный заголовок JPEG");
        result.writeShort(0xffd8);
        int marker=jpeg.readUnsignedShort();
        if(marker==0xffe0) {
            int size=jpeg.readUnsignedShort();
            if(size<2)throw new IOException("Некорректный заголовок JPEG APP0");
            byte[] app0=new byte[size-2];
            jpeg.readFully(app0);
            if(app0.length>=14&&app0[0]=='J'&&app0[1]=='F'&&app0[2]=='I'&&app0[3]=='F'&&app0[4]==0) {
                app0[7]=1;
                app0[8]=app0[10]=(byte)(dpi>>>8);
                app0[9]=app0[11]=(byte)dpi;
            }else writeJfif(result,dpi);
            result.writeShort(marker);
            result.writeShort(size);
            result.write(app0);
        }else {
            writeJfif(result,dpi);
            result.writeShort(marker);
        }
        byte[] buffer=new byte[65536];
        for(int count;(count=jpeg.read(buffer))!=-1;)result.write(buffer,0,count);
    }

    private static void writeJfif(DataOutputStream result,int dpi)throws IOException {
        result.writeShort(0xffe0);
        result.writeShort(16);
        result.write(new byte[]{'J','F','I','F',0,1,1,1});
        result.writeShort(dpi);
        result.writeShort(dpi);
        result.writeShort(0);
    }
}
