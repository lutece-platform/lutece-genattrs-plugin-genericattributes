/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.genericattributes.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/**
 * An image sent by a user is decoded only when its declared dimensions are below the maximum number of pixels
 */
public class ImageReadUtilsTest
{
    @Test
    public void testSmallImageDecoded( ) throws IOException
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream( );
        ImageIO.write( new BufferedImage( 20, 10, BufferedImage.TYPE_INT_RGB ), "png", out );

        BufferedImage image = ImageReadUtils.read( out.toByteArray( ), 1_000 );

        assertEquals( 20, image.getWidth( ) );
        assertEquals( 10, image.getHeight( ) );
    }

    @Test
    public void testNotAnImage( ) throws IOException
    {
        assertNull( ImageReadUtils.read( null, 1_000 ) );
        assertNull( ImageReadUtils.read( "not an image".getBytes( StandardCharsets.UTF_8 ), 1_000 ) );
    }

    /**
     * A file of a few bytes declaring 100,000 x 100,000 pixels is refused from its header, without being decoded
     */
    @Test
    public void testHugeDeclaredDimensionsRefused( ) throws IOException
    {
        byte [ ] header = pngHeader( 100_000, 100_000 );

        assertThrows( ImageReadUtils.ImageTooLargeException.class, ( ) -> ImageReadUtils.read( header, 50_000_000L ) );
    }

    private static byte [ ] pngHeader( int nWidth, int nHeight ) throws IOException
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream( );
        DataOutputStream data = new DataOutputStream( out );
        data.write( new byte [ ] {
                (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'
        } );
        ByteArrayOutputStream chunk = new ByteArrayOutputStream( );
        DataOutputStream chunkData = new DataOutputStream( chunk );
        chunkData.writeBytes( "IHDR" );
        chunkData.writeInt( nWidth );
        chunkData.writeInt( nHeight );
        chunkData.write( new byte [ ] {
                8, 2, 0, 0, 0
        } );
        byte [ ] chunkBytes = chunk.toByteArray( );
        data.writeInt( chunkBytes.length - 4 );
        data.write( chunkBytes );
        CRC32 crc = new CRC32( );
        crc.update( chunkBytes );
        data.writeInt( (int) crc.getValue( ) );
        return out.toByteArray( );
    }
}
