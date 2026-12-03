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
package fr.paris.lutece.plugins.genericattributes.service.entrytype;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.genericattributes.business.Entry;
import fr.paris.lutece.plugins.genericattributes.business.Field;
import fr.paris.lutece.test.LuteceTestCase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

/**
 * The value posted for a gallery question must be an image of the gallery configured for the question
 */
public class GalleryImageMembershipTest extends LuteceTestCase
{
    /**
     * Stands for plugin-galleryimage: the gallery "junitgallery" holds the file 42 only
     */
    @ApplicationScoped
    @Named( AbstractEntryTypeGalleryImage.BEAN_GALLERY_FILE_CHECKER )
    public static class JunitGalleryFileChecker implements BiPredicate<String, String>
    {
        /** Keys of the files of the gallery "junitgallery" */
        static final java.util.Set<String> FILES = java.util.concurrent.ConcurrentHashMap.newKeySet( );

        static
        {
            FILES.add( "42" );
        }

        @Override
        public boolean test( String strCodeGallery, String strFileKey )
        {
            return "junitgallery".equals( strCodeGallery ) && FILES.contains( strFileKey );
        }
    }

    /**
     * Stands for plugin-galleryimage: the provider that holds the images of the gallery "junitgallery", when the gallery kept one
     */
    @ApplicationScoped
    @Named( AbstractEntryTypeGalleryImage.BEAN_GALLERY_FILE_ORIGIN )
    public static class JunitGalleryFileOrigin implements java.util.function.BiFunction<String, String, String>
    {
        /** Provider of the files of the gallery "junitgallery", by key of file */
        static final java.util.Map<String, String> ORIGINS = new java.util.concurrent.ConcurrentHashMap<>( );

        @Override
        public String apply( String strCodeGallery, String strFileKey )
        {
            return "junitgallery".equals( strCodeGallery ) ? ORIGINS.get( strFileKey ) : null;
        }
    }

    static Entry entry( String strCodeGallery )
    {
        Entry entry = new Entry( );
        List<Field> listFields = new ArrayList<>( );

        if ( strCodeGallery != null )
        {
            Field field = new Field( );
            field.setCode( AbstractEntryTypeGalleryImage.PARAMETER_CODE_GALLERY );
            field.setValue( strCodeGallery );
            listFields.add( field );
        }

        entry.setFields( listFields );
        return entry;
    }

    @Test
    public void testMembership( )
    {
        assertTrue( AbstractEntryTypeGalleryImage.isFileOfGallery( entry( "junitgallery" ), "42" ), "image of the gallery" );
        assertFalse( AbstractEntryTypeGalleryImage.isFileOfGallery( entry( "junitgallery" ), "43" ), "file outside the gallery" );
        assertFalse( AbstractEntryTypeGalleryImage.isFileOfGallery( entry( "othergallery" ), "42" ), "image of another gallery" );
        assertFalse( AbstractEntryTypeGalleryImage.isFileOfGallery( entry( null ), "42" ), "question without gallery" );
        assertFalse( AbstractEntryTypeGalleryImage.isFileOfGallery( entry( "junitgallery" ), "42 OR 1=1" ), "not a number" );
    }
}
