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
package fr.paris.lutece.plugins.genericattributes.service.upload;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import fr.paris.lutece.portal.service.util.AppLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.apache.commons.lang3.StringUtils;

import fr.paris.lutece.plugins.asynchronousupload.service.AbstractAsynchronousUploadHandler;
import fr.paris.lutece.plugins.genericattributes.business.Entry;
import fr.paris.lutece.plugins.genericattributes.business.EntryHome;
import fr.paris.lutece.plugins.genericattributes.business.GenericAttributeError;
import fr.paris.lutece.plugins.genericattributes.service.entrytype.EntryTypeServiceManager;
import fr.paris.lutece.plugins.genericattributes.service.entrytype.IEntryTypeService;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.upload.MultipartItem;
import fr.paris.lutece.portal.service.util.AppException;
import fr.paris.lutece.util.filesystem.UploadUtil;

/**
 * Abstract class to manage uploaded files for generic attributes entries of type files
 */
public abstract class AbstractGenAttUploadHandler extends AbstractAsynchronousUploadHandler
{
    private static final String PREFIX_ENTRY_ID = IEntryTypeService.PREFIX_ATTRIBUTE;
    // a field name is "attribute<id>", or "nIt<n>_attribute<id>" in an iteration: a longer name is refused before any processing
    private static final int MAX_FIELD_NAME_LENGTH = 100;
    private static final String PARAMETER_FIELD_NAME = "fieldname";

    // Locks of the uploads of a session to a field, by stripes: the check of the number of files and the add are atomic
    private static final int NB_UPLOAD_LOCKS = 64;
    private static final Object [ ] UPLOAD_LOCKS = new Object [ NB_UPLOAD_LOCKS ];

    static
    {
        for ( int i = 0; i < NB_UPLOAD_LOCKS; i++ )
        {
            UPLOAD_LOCKS [i] = new Object( );
        }
    }

    // Error messages
    private static final String ERROR_MESSAGE_UNKNOWN_ERROR = "genericattributes.message.unknownError";

    /**
     * Session attribute holding the uploaded files, by field name. The files are kept in the session, not in this instance: a
     * replicated session brings them to the instance that handles the next request.
     */
    // One attribute for all the files, on purpose: one attribute per file avoids lost updates between concurrent uploads served by
    // two instances, but OpenLiberty sessionCache then lets an instance that already holds the session in memory miss the files
    // uploaded on another instance (reproduced). Remaining limit: two uploads of one session at the same time on two instances can
    // lose a file (the last map written wins).
    private static final String SESSION_ATTRIBUTE_UPLOADED_FILES = "genericattributes.asynchronousUploadedFiles";

    /**
     * {@inheritDoc}
     * <p>
     * The uploads of a session to a field are processed one at a time: otherwise parallel uploads could all pass the check of the
     * maximum number of files (canUploadFiles) before any of them adds its file.
     * </p>
     */
    @Override
    public void process( HttpServletRequest request, HttpServletResponse response, Map<String, Object> map, List<MultipartItem> listFileItemsToUpload )
    {
        synchronized( getUploadLock( request.getSession( ), request.getParameter( PARAMETER_FIELD_NAME ) ) )
        {
            super.process( request, response, map, listFileItemsToUpload );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String canUploadFiles( HttpServletRequest request, String strFieldName, List<MultipartItem> listFileItemsToUpload, Locale locale )
    {
        if ( StringUtils.isNotBlank( strFieldName ) && ( strFieldName.length( ) > PREFIX_ENTRY_ID.length( ) ) )
        {
            String strIdEntry = getEntryIdFromFieldName( strFieldName );

            if ( StringUtils.isEmpty( strIdEntry ) || !StringUtils.isNumeric( strIdEntry ) )
            {
                return I18nService.getLocalizedString( ERROR_MESSAGE_UNKNOWN_ERROR, locale );
            }

            int nIdEntry = Integer.parseInt( strIdEntry );
            Entry entry = EntryHome.findByPrimaryKey( nIdEntry );

            List<MultipartItem> listUploadedFileItems = getListUploadedFiles( strFieldName, request.getSession( ) );

            if ( entry != null )
            {
                GenericAttributeError error = EntryTypeServiceManager.getEntryTypeService( entry ).canUploadFiles( entry, listUploadedFileItems,
                        listFileItemsToUpload, locale );

                if ( error != null )
                {
                    return error.getErrorMessage( );
                }

                return null;
            }
        }

        return I18nService.getLocalizedString( ERROR_MESSAGE_UNKNOWN_ERROR, locale );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<MultipartItem> getListUploadedFiles( String strFieldName, HttpSession session )
    {
        if ( StringUtils.isBlank( strFieldName ) )
        {
            throw new AppException( "id field name is not provided for the current file upload" );
        }

        return getSessionFiles( session ).computeIfAbsent( strFieldName, s -> new SessionMultipartItemList( ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addFileItemToUploadedFilesList( MultipartItem fileItem, String strFieldName, HttpServletRequest request )
    {
        // This is the name that will be displayed in the form. We keep
        // the original name, but clean it to make it cross-platform.
        String strFileName = UploadUtil.cleanFileName( fileItem.getName( ).trim( ) );

        // Check if this file has not already been uploaded
        List<MultipartItem> uploadedFiles = getListUploadedFiles( strFieldName, request.getSession( ) );

        if ( uploadedFiles == null )
        {
            return;
        }

        synchronized( getUploadLock( request.getSession( ), strFieldName ) )
        {
            boolean bNew = true;

            if ( !uploadedFiles.isEmpty( ) )
            {
                Iterator<MultipartItem> iterUploadedFiles = uploadedFiles.iterator( );

                while ( bNew && iterUploadedFiles.hasNext( ) )
                {
                    MultipartItem uploadedFile = iterUploadedFiles.next( );
                    String strUploadedFileName = UploadUtil.cleanFileName( uploadedFile.getName( ).trim( ) );
                    // If we find a file with the same name and the same
                    // length, we consider that the current file has
                    // already been uploaded
                    bNew = !( StringUtils.equals( strUploadedFileName, strFileName ) && ( uploadedFile.getSize( ) == fileItem.getSize( ) ) );
                }
            }

            if ( bNew )
            {
                uploadedFiles.add( fileItem );
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeFileItem( String strFieldName, HttpSession session, int nIndex )
    {
        synchronized( getUploadLock( session, strFieldName ) )
        {
            super.removeFileItem( strFieldName, session, nIndex );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeSessionFiles( HttpSession session )
    {
        @SuppressWarnings( "unchecked" )
        Map<String, List<MultipartItem>> mapFileItemsSession = (Map<String, List<MultipartItem>>) session.getAttribute( SESSION_ATTRIBUTE_UPLOADED_FILES );

        if ( mapFileItemsSession == null )
        {
            return;
        }

        for ( List<MultipartItem> fileItems : mapFileItemsSession.values( ) )
        {
            deleteFiles( fileItems );
        }

        session.removeAttribute( SESSION_ATTRIBUTE_UPLOADED_FILES );
    }

    private void deleteFiles( List<MultipartItem> fileItems )
    {
        for ( MultipartItem fileItem : fileItems )
        {
            try
            {
                fileItem.delete( );
            }
            catch ( IOException e )
            {
                AppLogService.error( "Unable to delete uploaded file " + fileItem.getName( ), e );
            }
        }
    }

    /**
     * Gets the lock of the uploads of a session to a field
     *
     * @param session
     *            the session
     * @param strFieldName
     *            the field name
     * @return the lock
     */
    private static Object getUploadLock( HttpSession session, String strFieldName )
    {
        return UPLOAD_LOCKS [Math.floorMod( Objects.hash( session.getId( ), strFieldName ), NB_UPLOAD_LOCKS )];
    }

    /**
     * Build the field name from a given id entry i.e. : form_1
     * 
     * @param strIdEntry
     *            the id entry
     * @return the field name
     */
    protected String buildFieldName( String strIdEntry )
    {
        return PREFIX_ENTRY_ID + strIdEntry;
    }

    /**
     * Get the id of the entry associated with a given field name
     * 
     * @param strFieldName
     *            The name of the field
     * @return The id of the entry
     */
    protected String getEntryIdFromFieldName( String strFieldName )
    {
        return entryIdOf( strFieldName );
    }

    /**
     * Gives the id of the entry ending a field name
     *
     * @param strFieldName
     *            the field name
     * @return the id of the entry, or null
     */
    static String entryIdOf( String strFieldName )
    {
        if ( StringUtils.isEmpty( strFieldName ) || ( strFieldName.length( ) < PREFIX_ENTRY_ID.length( ) )
                || ( strFieldName.length( ) > MAX_FIELD_NAME_LENGTH ) )
        {
            return null;
        }

        // the digits ending the name, after at least one other character (read from the end, in linear time: a regular expression with
        // backtracking costs n^2 on a long name without final digit)
        int nStart = strFieldName.length( );

        while ( nStart > 0 && strFieldName.charAt( nStart - 1 ) >= '0' && strFieldName.charAt( nStart - 1 ) <= '9' )
        {
            nStart--;
        }

        if ( nStart == 0 || nStart == strFieldName.length( ) )
        {
            return null;
        }

        return strFieldName.substring( nStart );
    }

    /**
     * Gets the uploaded files of the session, by field name. The map is modified in place: the session must be written back
     * after each request that reads it (OpenLiberty sessionCache writeContents=GET_AND_SET_ATTRIBUTES)
     *
     * @param session
     *            the session
     * @return the uploaded files, by field name
     */
    @SuppressWarnings( "unchecked" )
    private Map<String, List<MultipartItem>> getSessionFiles( HttpSession session )
    {
        Map<String, List<MultipartItem>> mapFileItemsSession = (Map<String, List<MultipartItem>>) session.getAttribute( SESSION_ATTRIBUTE_UPLOADED_FILES );

        if ( mapFileItemsSession == null )
        {
            // Concurrent uploads of the same session on this instance must share one map
            synchronized( this )
            {
                mapFileItemsSession = (Map<String, List<MultipartItem>>) session.getAttribute( SESSION_ATTRIBUTE_UPLOADED_FILES );
                if ( mapFileItemsSession == null )
                {
                    mapFileItemsSession = new ConcurrentHashMap<>( );
                    session.setAttribute( SESSION_ATTRIBUTE_UPLOADED_FILES, mapFileItemsSession );
                }
            }
        }

        return mapFileItemsSession;
    }
}
