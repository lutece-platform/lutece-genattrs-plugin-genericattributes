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

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import fr.paris.lutece.portal.service.util.AppPropertiesService;

/**
 * Decoding of an image sent by a user. The dimensions declared by the image are read first: a small, very compressible file can declare dimensions
 * whose decoding needs gigabytes of memory, so an image larger than a maximum number of pixels is refused before it is decoded.
 */
public final class ImageReadUtils
{
    /** Maximum number of pixels (width x height) of an image sent by a user */
    public static final String PROPERTY_MAX_PIXELS = "genericattributes.image.maxPixels";
    private static final int DEFAULT_MAX_PIXELS = 50_000_000;

    /**
     * An image whose dimensions exceed the maximum number of pixels
     */
    public static class ImageTooLargeException extends IOException
    {
        private static final long serialVersionUID = 1L;

        /**
         * @param nWidth
         *            the declared width
         * @param nHeight
         *            the declared height
         */
        public ImageTooLargeException( int nWidth, int nHeight )
        {
            super( "Image of " + nWidth + " x " + nHeight + " pixels refused" );
        }
    }

    private ImageReadUtils( )
    {
    }

    /**
     * @return the maximum number of pixels of an image sent by a user
     */
    public static long getMaxPixels( )
    {
        return AppPropertiesService.getPropertyInt( PROPERTY_MAX_PIXELS, DEFAULT_MAX_PIXELS );
    }

    /**
     * Decodes an image, after checking its declared dimensions
     *
     * @param bytes
     *            the content of the file
     * @return the image, or null if the content is not an image of a supported format
     * @throws ImageTooLargeException
     *             if the image declares more pixels than the maximum
     * @throws IOException
     *             if the image can not be read
     */
    public static BufferedImage read( byte [ ] bytes ) throws IOException
    {
        return read( bytes, getMaxPixels( ) );
    }

    /**
     * Decodes an image, after checking its declared dimensions
     *
     * @param bytes
     *            the content of the file
     * @param lMaxPixels
     *            the maximum number of pixels
     * @return the image, or null if the content is not an image of a supported format
     * @throws ImageTooLargeException
     *             if the image declares more pixels than the maximum
     * @throws IOException
     *             if the image can not be read
     */
    static BufferedImage read( byte [ ] bytes, long lMaxPixels ) throws IOException
    {
        if ( bytes == null )
        {
            return null;
        }

        try ( ImageInputStream input = ImageIO.createImageInputStream( new ByteArrayInputStream( bytes ) ) )
        {
            Iterator<ImageReader> readers = ( input != null ) ? ImageIO.getImageReaders( input ) : null;

            if ( readers == null || !readers.hasNext( ) )
            {
                return null;
            }

            ImageReader reader = readers.next( );

            try
            {
                reader.setInput( input, true, true );
                int nWidth = reader.getWidth( 0 );
                int nHeight = reader.getHeight( 0 );

                if ( (long) nWidth * nHeight > lMaxPixels )
                {
                    throw new ImageTooLargeException( nWidth, nHeight );
                }

                return reader.read( 0 );
            }
            finally
            {
                reader.dispose( );
            }
        }
    }
}
