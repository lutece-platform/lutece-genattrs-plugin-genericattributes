/*
 * Copyright (c) 2002-2026, City of Paris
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
package fr.paris.lutece.plugins.genericattributes.service.upload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.genericattributes.business.Entry;
import fr.paris.lutece.plugins.genericattributes.business.GenAttFileItem;
import fr.paris.lutece.plugins.genericattributes.business.GenericAttributeError;
import fr.paris.lutece.plugins.genericattributes.service.entrytype.AbstractEntryTypeTextArea;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.upload.MultipartItem;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import fr.paris.lutece.test.mocks.MockHttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpSession;

/**
 * F08-2 / G01-7: the limits of an upload cannot be bypassed by an anonymous visitor: only the field name the screens give to the question opens a
 * list of files (so a count of its maximum number of files), a question that is not of a file type accepts no file, and the files a session keeps
 * are bounded in total
 */
public class AbstractGenAttUploadHandlerLimitsTest extends LuteceTestCase
{
    private static final String MESSAGE_UNKNOWN_ERROR = "genericattributes.message.unknownError";
    private static final String MESSAGE_SESSION_MAX_SIZE = "genericattributes.message.error.uploading_file.session_max_size";

    @Test
    public void testOnlyTheFieldNamesOfTheScreensAreAccepted( )
    {
        LimitsTestHandler handler = new LimitsTestHandler( );

        assertTrue( handler.isFieldNameOfEntry( "attribute12", "12" ) );
        assertTrue( handler.isFieldNameOfEntry( "nIt3_attribute12", "12" ) );
        assertFalse( handler.isFieldNameOfEntry( "a_12", "12" ) );
        assertFalse( handler.isFieldNameOfEntry( "zz12", "12" ) );
        assertFalse( handler.isFieldNameOfEntry( "xattribute12", "12" ) );
        assertFalse( handler.isFieldNameOfEntry( "attribute012", "12" ) );
        assertFalse( handler.isFieldNameOfEntry( "nIt_attribute12", "12" ) );
        assertFalse( handler.isFieldNameOfEntry( "attribute12_confirm_field", "12" ) );
    }

    /**
     * Another spelling of the field of a question is refused before the question is read: it would have opened a new count of its files
     */
    @Test
    public void testAnotherSpellingOfTheFieldIsRefused( )
    {
        LimitsTestHandler handler = new LimitsTestHandler( );
        HttpSession session = new MockHttpSession( );

        for ( String strFieldName : new String [ ] { "a_12", "b_12", "zz12", "nIt7_attribute12x" } )
        {
            String strError = handler.canUploadFiles( newRequest( session ), strFieldName, files( 10 ), Locale.ENGLISH );
            assertEquals( I18nService.getLocalizedString( MESSAGE_UNKNOWN_ERROR, Locale.ENGLISH ), strError, strFieldName );
        }
    }

    /**
     * The files kept by a session, all fields together, are bounded (100 MB by default): an upload that would exceed it is refused
     */
    @Test
    public void testTheFilesOfASessionAreBounded( )
    {
        LimitsTestHandler handler = new LimitsTestHandler( );
        HttpSession session = new MockHttpSession( );
        handler.getListUploadedFiles( "attribute1", session ).addAll( files( 70_000_000L ) );
        handler.getListUploadedFiles( "nIt2_attribute3", session ).addAll( files( 40_000_000L ) );

        String strError = handler.canUploadFiles( newRequest( session ), "attribute987654321", files( 1_000_000L ), Locale.ENGLISH );

        assertEquals( I18nService.getLocalizedString( MESSAGE_SESSION_MAX_SIZE, Locale.ENGLISH ), strError );
    }

    /**
     * Under the maximum size of the session, the upload goes on to the checks of the question (here: an unknown question)
     */
    @Test
    public void testUnderTheMaximumSizeTheQuestionIsChecked( )
    {
        LimitsTestHandler handler = new LimitsTestHandler( );
        HttpSession session = new MockHttpSession( );
        handler.getListUploadedFiles( "attribute1", session ).addAll( files( 60_000_000L ) );

        String strError = handler.canUploadFiles( newRequest( session ), "attribute987654321", files( 1_000_000L ), Locale.ENGLISH );

        assertEquals( I18nService.getLocalizedString( MESSAGE_UNKNOWN_ERROR, Locale.ENGLISH ), strError );
    }

    /**
     * A question that is not of a file type accepts no file (it used to accept any file, without limit of number or size)
     */
    @Test
    public void testAQuestionWithoutFileAcceptsNoFile( )
    {
        GenericAttributeError error = new TextAreaType( ).canUploadFiles( new Entry( ), new ArrayList<>( ), files( 10 ), Locale.ENGLISH );

        assertNotNull( error );
        assertFalse( error.getErrorMessage( ).isEmpty( ) );
    }

    private static List<MultipartItem> files( long lSize )
    {
        List<MultipartItem> listFiles = new ArrayList<>( );
        listFiles.add( new GenAttFileItem( "x".getBytes( ), "file.bin" )
        {
            @Override
            public long getSize( )
            {
                return lSize;
            }
        } );
        return listFiles;
    }

    private static HttpServletRequest newRequest( HttpSession session )
    {
        return new HttpServletRequestWrapper( new MockHttpServletRequest( ) )
        {
            @Override
            public HttpSession getSession( )
            {
                return session;
            }

            @Override
            public HttpSession getSession( boolean bCreate )
            {
                return session;
            }
        };
    }

    private static final class TextAreaType extends AbstractEntryTypeTextArea
    {
        @Override
        public String getTemplateHtmlForm( Entry entry, boolean bDisplayFront )
        {
            return null;
        }

        @Override
        public String getTemplateCreate( Entry entry, boolean bDisplayFront )
        {
            return null;
        }

        @Override
        public String getTemplateModify( Entry entry, boolean bDisplayFront )
        {
            return null;
        }
    }

    private static final class LimitsTestHandler extends AbstractGenAttUploadHandler
    {
        @Override
        public boolean hasAddFileFlag( HttpServletRequest request, String strFieldName )
        {
            return false;
        }

        @Override
        public boolean hasRemoveFlag( HttpServletRequest request, String strFieldName )
        {
            return false;
        }

        @Override
        public void doRemoveFile( HttpServletRequest request, String strFieldName )
        {
            // no-op
        }

        @Override
        public void addFilesUploadedSynchronously( HttpServletRequest request, String strFieldName )
        {
            // no-op
        }

        @Override
        public String getHandlerName( )
        {
            return "limits";
        }
    }
}
