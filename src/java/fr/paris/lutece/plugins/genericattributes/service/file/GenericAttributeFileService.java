/*
 * Copyright (c) 2002-2024, City of Paris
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
package fr.paris.lutece.plugins.genericattributes.service.file;

import fr.paris.lutece.portal.service.util.RepeatedErrorLog;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import fr.paris.lutece.portal.business.file.File;
import fr.paris.lutece.portal.service.file.FileService;
import fr.paris.lutece.portal.service.file.FileServiceException;
import fr.paris.lutece.portal.service.upload.MultipartItem;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.portal.service.util.AppPropertiesService;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;

@ApplicationScoped
public class GenericAttributeFileService
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final RepeatedErrorLog READ_ERRORS = new RepeatedErrorLog( LOGGER );
	private static final String PROPERTY_FILESTORESERVICE_PREFIX = "genericattributes.filestoreservice";
	private static final String PROPERTY_FILESTORESERVICE_DEFAULT_SUFFIX = "default";

	/**
	 * Name of the file store provider of the files attached to the questions themselves (the downloadable file of a comment question).
	 * Only the key of such a file is kept with the question: the name of its provider is fixed, so that the file is stored, served and
	 * removed through the same provider whatever the configuration of the site becomes.
	 */
	public static final String QUESTION_FILE_STORE_PROVIDER_NAME = "defaultDatabaseFileStoreProvider";

    private Map<String,String> _entryTypeFileServices;

    @Inject
    private FileService _fileService;

    /**
     * Initializes the service.
     */
    @PostConstruct
    public void init( )
    {
    	List<String> keyList = AppPropertiesService.getKeys( PROPERTY_FILESTORESERVICE_PREFIX );
    	_entryTypeFileServices = new HashMap<>( );
    	if ( keyList != null )
    	{
    		keyList.stream( ).forEach( s -> {
    			String strProviderName = AppPropertiesService.getProperty( s );
    			String strEntryType = getEntryTypeOfProperty( s );
    			if ( StringUtils.isNotBlank( strProviderName ) && strEntryType != null )
    			{
    				_entryTypeFileServices.put( strEntryType, strProviderName.trim( ) );
    			}
    		} );
    	}
    }

    /**
     * Get the entry type a property gives the file store provider of. The providers are looked up by entry type (or "default"): it is
     * the end of the name of the property.
     * 
     * @param strPropertyName
     *            the name of the property, genericattributes.filestoreservice.&lt;entry type&gt;
     * @return the entry type (or "default"), null if the property is not one of the file store providers
     */
    static String getEntryTypeOfProperty( String strPropertyName )
    {
        String strPrefix = PROPERTY_FILESTORESERVICE_PREFIX + ".";

        if ( ( strPropertyName == null ) || !strPropertyName.startsWith( strPrefix ) || ( strPropertyName.length( ) == strPrefix.length( ) ) )
        {
            return null;
        }

        return strPropertyName.substring( strPrefix.length( ) );
    }
    
    /**
     * get FileStoreServiceProvider name for entry type :
     * - returns the entry type FileService (if set)
     * - otherwise, returns the GenAttr default FileService (if set)
     * - otherwise, returns the lutece default FileService 
     * 
     * @param strEntryType
     * @return the name of the FileStoreServiceProvider
     */
    public String getFileStoreProviderName( String strEntryType )
    {
    	if (strEntryType != null ) 
    	{
    		if ( _entryTypeFileServices.containsKey( strEntryType ))
    		{
    			return _entryTypeFileServices.get( strEntryType );
    		}
    	}
    	
    	if ( _entryTypeFileServices.containsKey( PROPERTY_FILESTORESERVICE_DEFAULT_SUFFIX ))
		{
			return _entryTypeFileServices.get( PROPERTY_FILESTORESERVICE_DEFAULT_SUFFIX );
		}
    	
    	return _fileService.getFileStoreServiceProvider( ).getName( );
    }
    
    /**
     * get FileStoreServiceProvider name  :
     * - returns the GenAttr default FileService (if set)
     * - otherwise, returns the lutece default FileService 
     * 
     * Use getFileStoreProviderName( String strEntryType ) to get entryType specific File service
     * 
     * @return the name of the FileStoreServiceProvider
     */
    public String getFileStoreProviderName(  )
    {
    	return getFileStoreProviderName( null );
    }

    /**
     * Returns the CDI-managed instance of this service.
     *
     * @return the instance
     * @deprecated since 3.0, use {@code @Inject GenericAttributeFileService} instead
     */
    @Deprecated( since = "3.0", forRemoval = true )
    public static GenericAttributeFileService getInstance( )
    {
        return CDI.current( ).select( GenericAttributeFileService.class ).get( );
    }

    /**
     * Save a file
     * 
     * @param file The lutece file in default generic file Service
     * @return The key of the file
     */
    public String save( File file)
    {
    	return save( file, null);
    }
    /**
     * Save a file
     * 
     * @param file The lutece file
     * @param strEntryType the entry type
     * @return The key of the file
     */
    public String save( File file, String strEntryType)
    {
        try
        {
        	if ( file.getOrigin( ) == null )
        	{
        		file.setOrigin( getFileStoreProviderName( strEntryType ) );
        	}
        	
        	return _fileService.getFileStoreServiceProvider( file.getOrigin( ) ).storeFile( file );
        }
        catch( FileServiceException e )
        {
            LOGGER.error( "A file of an answer could not be stored", e );
            return null;
        }
    }

    /**
     * Save a file
     * 
     * @param file The multipartItem
     * @param strEntryType the entry type
     * @return The key of the file
     */
    public String save( MultipartItem file, String strEntryType)
    {
        try
        {        	
        	return _fileService.getFileStoreServiceProvider( getFileStoreProviderName( strEntryType )  ).storeFileItem( file );
        }
        catch( FileServiceException e )
        {
            LOGGER.error( "A file of an answer could not be stored", e );
            return null;
        }
    }
    
    /**
     * Get the name of the file store provider of the files attached to the questions themselves
     * 
     * @return the name of the provider, always {@value #QUESTION_FILE_STORE_PROVIDER_NAME}
     */
    public String getQuestionFileStoreProviderName( )
    {
        return QUESTION_FILE_STORE_PROVIDER_NAME;
    }

    /**
     * Save the file attached to a question
     * 
     * @param file
     *            The multipartItem
     * @return The key of the file, or null if it cannot be stored
     */
    public String saveQuestionFile( MultipartItem file )
    {
        try
        {
            return _fileService.getFileStoreServiceProvider( QUESTION_FILE_STORE_PROVIDER_NAME ).storeFileItem( file );
        }
        catch( FileServiceException e )
        {
            LOGGER.error( "A file of a question could not be stored", e );
            return null;
        }
    }

    /**
     * Delete the file attached to a question
     * 
     * @param strKey
     *            The key of the file
     */
    public void deleteQuestionFile( String strKey )
    {
        delete( strKey, QUESTION_FILE_STORE_PROVIDER_NAME );
    }

    /**
     * Load a file
     * 
     * @param strKey
     *            The key of the file
     * @return The file
     */
    public File load( String strKey, String strOrigin )
    {
        try
        {
        	if ( StringUtils.isEmpty( strOrigin ) )
        	{
        		strOrigin =  getFileStoreProviderName( ) ;
        	}
        	
            return _fileService.getFileStoreServiceProvider( strOrigin ).getFile( strKey );
        }
        catch( FileServiceException e )
        {
            READ_ERRORS.error( "read." + strOrigin, "A file of the store " + strOrigin + " cannot be read", e );
            return null;
        }
    }

    /**
     * Delete a file
     * 
     * @param strKey
     *            The key of the file
     */
    public void delete( String strKey, String strOrigin )
    {
        try
        {
        	if ( StringUtils.isEmpty( strOrigin ) )
        	{
        		strOrigin =  getFileStoreProviderName( );
        	}
        	
            _fileService.getFileStoreServiceProvider( strOrigin ).delete( strKey );
        }
        catch( FileServiceException e )
        {
            LOGGER.error( "A file could not be deleted", e );
        }
    }

    /**
     * Update a file
     *
     * @param file The lutece file
     * @param strEntryType the entry type
     * @return The key of the file
     */
    public String update( File file, String strEntryType )
    {
        try
        {
            if ( file.getOrigin( ) == null )
            {
                file.setOrigin( getFileStoreProviderName( strEntryType ) );
            }

            String strOldFileKey = file.getFileKey( );
            String strNewFileKey = _fileService.getFileStoreServiceProvider( file.getOrigin( ) ).storeFile( file );

            _fileService.getFileStoreServiceProvider( file.getOrigin( ) ).delete( strOldFileKey );

            return strNewFileKey;
        }
        catch( FileServiceException e )
        {
            LOGGER.error( "A file could not be replaced", e );
            return null;
        }
    }

}
